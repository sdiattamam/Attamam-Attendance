-- ============================================================================
-- ATTAMAM ATTENDANCE SYSTEM - SD ISLAM AT-TAMAM
-- Skrip Inisialisasi Database, Trigger Keamanan, RLS & Storage Buckets
-- Jalankan seluruh skrip ini di Supabase Dashboard -> SQL Editor -> New Query
-- ============================================================================

-- 1. EKSTENSI YANG DIPERLUKAN
CREATE EXTENSION IF NOT EXISTS "pgcrypto";

-- ============================================================================
-- 2. PEMBUATAN TABEL UTAMA
-- ============================================================================

-- 2.1 Tabel profiles (terhubung 1-ke-1 dengan auth.users)
CREATE TABLE IF NOT EXISTS public.profiles (
    id UUID PRIMARY KEY REFERENCES auth.users(id) ON DELETE CASCADE,
    nip TEXT UNIQUE,
    full_name TEXT NOT NULL,
    department TEXT NOT NULL DEFAULT 'Guru',
    role TEXT NOT NULL DEFAULT 'employee'
        CHECK (role IN ('employee', 'admin')),
    face_embedding TEXT, -- Array Float dalam format JSON String (contoh: "[0.012,-0.045,...]")
    avatar_url TEXT,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

-- 2.2 Tabel office_locations (titik koordinat & radius geofencing sekolah)
CREATE TABLE IF NOT EXISTS public.office_locations (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    name TEXT NOT NULL,
    latitude DOUBLE PRECISION NOT NULL CHECK (latitude BETWEEN -90.0 AND 90.0),
    longitude DOUBLE PRECISION NOT NULL CHECK (longitude BETWEEN -180.0 AND 180.0),
    radius_meters INT NOT NULL DEFAULT 100 CHECK (radius_meters > 0 AND radius_meters <= 5000),
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

-- 2.3 Tabel attendances (catatan absensi harian)
CREATE TABLE IF NOT EXISTS public.attendances (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id UUID NOT NULL REFERENCES public.profiles(id) ON DELETE CASCADE,
    date DATE NOT NULL DEFAULT CURRENT_DATE,
    clock_in_time TIMESTAMPTZ,
    clock_out_time TIMESTAMPTZ,
    clock_in_lat DOUBLE PRECISION CHECK (clock_in_lat IS NULL OR clock_in_lat BETWEEN -90.0 AND 90.0),
    clock_in_lng DOUBLE PRECISION CHECK (clock_in_lng IS NULL OR clock_in_lng BETWEEN -180.0 AND 180.0),
    clock_out_lat DOUBLE PRECISION CHECK (clock_out_lat IS NULL OR clock_out_lat BETWEEN -90.0 AND 90.0),
    clock_out_lng DOUBLE PRECISION CHECK (clock_out_lng IS NULL OR clock_out_lng BETWEEN -180.0 AND 180.0),
    photo_url TEXT,
    status TEXT NOT NULL DEFAULT 'hadir'
        CHECK (status IN ('hadir', 'terlambat', 'izin', 'sakit')),
    similarity_score DOUBLE PRECISION
        CHECK (similarity_score IS NULL OR similarity_score BETWEEN -1.0 AND 1.0),
    notes TEXT,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT attendances_user_date_unique UNIQUE (user_id, date),
    CONSTRAINT attendances_clock_order_check CHECK (
        clock_out_time IS NULL OR clock_in_time IS NULL OR clock_out_time >= clock_in_time
    )
);

-- 2.4 Tabel leave_requests (pengajuan izin / sakit / cuti)
CREATE TABLE IF NOT EXISTS public.leave_requests (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id UUID NOT NULL REFERENCES public.profiles(id) ON DELETE CASCADE,
    leave_type TEXT NOT NULL CHECK (leave_type IN ('izin', 'sakit', 'cuti')),
    start_date DATE NOT NULL,
    end_date DATE NOT NULL,
    reason TEXT NOT NULL CHECK (char_length(trim(reason)) >= 3),
    status TEXT NOT NULL DEFAULT 'pending'
        CHECK (status IN ('pending', 'approved', 'rejected')),
    reviewed_by UUID REFERENCES public.profiles(id) ON DELETE SET NULL,
    reviewed_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT leave_requests_date_range_check CHECK (end_date >= start_date)
);

-- ============================================================================
-- 3. INDEX UNTUK PERFORMA QUERY
-- ============================================================================

CREATE INDEX IF NOT EXISTS idx_profiles_role ON public.profiles(role);
CREATE INDEX IF NOT EXISTS idx_attendances_user_date ON public.attendances(user_id, date DESC);
CREATE INDEX IF NOT EXISTS idx_attendances_date ON public.attendances(date DESC);
CREATE INDEX IF NOT EXISTS idx_attendances_status ON public.attendances(status);
CREATE INDEX IF NOT EXISTS idx_leave_requests_user_status ON public.leave_requests(user_id, status);
CREATE INDEX IF NOT EXISTS idx_leave_requests_dates ON public.leave_requests(start_date, end_date);
CREATE INDEX IF NOT EXISTS idx_office_locations_active ON public.office_locations(is_active);

-- ============================================================================
-- 4. FUNGSI BANTU & TRIGGER KEAMANAN
-- ============================================================================

-- 4.1 Helper: Perbarui kolom updated_at otomatis
CREATE OR REPLACE FUNCTION public.set_updated_at()
RETURNS TRIGGER
LANGUAGE plpgsql
SET search_path = ''
AS $$
BEGIN
    NEW.updated_at := NOW();
    RETURN NEW;
END;
$$;

DROP TRIGGER IF EXISTS trg_profiles_updated_at ON public.profiles;
CREATE TRIGGER trg_profiles_updated_at
    BEFORE UPDATE ON public.profiles
    FOR EACH ROW EXECUTE FUNCTION public.set_updated_at();

DROP TRIGGER IF EXISTS trg_office_locations_updated_at ON public.office_locations;
CREATE TRIGGER trg_office_locations_updated_at
    BEFORE UPDATE ON public.office_locations
    FOR EACH ROW EXECUTE FUNCTION public.set_updated_at();

DROP TRIGGER IF EXISTS trg_attendances_updated_at ON public.attendances;
CREATE TRIGGER trg_attendances_updated_at
    BEFORE UPDATE ON public.attendances
    FOR EACH ROW EXECUTE FUNCTION public.set_updated_at();

DROP TRIGGER IF EXISTS trg_leave_requests_updated_at ON public.leave_requests;
CREATE TRIGGER trg_leave_requests_updated_at
    BEFORE UPDATE ON public.leave_requests
    FOR EACH ROW EXECUTE FUNCTION public.set_updated_at();

-- 4.2 Helper: Cek apakah user saat ini adalah admin (SECURITY DEFINER cegah rekursi RLS)
CREATE OR REPLACE FUNCTION public.is_admin()
RETURNS BOOLEAN
LANGUAGE sql
STABLE
SECURITY DEFINER
SET search_path = ''
AS $$
    SELECT EXISTS (
        SELECT 1
        FROM public.profiles
        WHERE id = (SELECT auth.uid())
          AND role = 'admin'
    );
$$;

REVOKE ALL ON FUNCTION public.is_admin() FROM PUBLIC;
GRANT EXECUTE ON FUNCTION public.is_admin() TO authenticated;

-- 4.3 Otomatis buat profil saat registrasi auth.users (role selalu 'employee')
CREATE OR REPLACE FUNCTION public.handle_new_user()
RETURNS TRIGGER
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = ''
AS $$
BEGIN
    INSERT INTO public.profiles (id, nip, full_name, department, role)
    VALUES (
        NEW.id,
        NULLIF(TRIM(COALESCE(NEW.raw_user_meta_data ->> 'nip', '')), ''),
        COALESCE(NULLIF(TRIM(NEW.raw_user_meta_data ->> 'full_name'), ''), split_part(NEW.email, '@', 1)),
        COALESCE(NULLIF(TRIM(NEW.raw_user_meta_data ->> 'department'), ''), 'Guru'),
        'employee'
    )
    ON CONFLICT (id) DO NOTHING;
    RETURN NEW;
END;
$$;

DROP TRIGGER IF EXISTS on_auth_user_created ON auth.users;
CREATE TRIGGER on_auth_user_created
    AFTER INSERT ON auth.users
    FOR EACH ROW EXECUTE FUNCTION public.handle_new_user();

-- 4.4 Cegah karyawan mengubah role miliknya sendiri menjadi admin
-- (Tetap mengizinkan SQL Editor / service_role untuk setup admin pertama)
CREATE OR REPLACE FUNCTION public.prevent_role_self_escalation()
RETURNS TRIGGER
LANGUAGE plpgsql
SET search_path = ''
AS $$
BEGIN
    IF current_user IN ('postgres', 'supabase_admin', 'service_role') THEN
        RETURN NEW;
    END IF;

    IF NEW.role IS DISTINCT FROM OLD.role AND NOT public.is_admin() THEN
        RAISE EXCEPTION 'Hanya admin yang dapat mengubah peran (role) pengguna.';
    END IF;
    RETURN NEW;
END;
$$;

DROP TRIGGER IF EXISTS trg_prevent_role_self_escalation ON public.profiles;
CREATE TRIGGER trg_prevent_role_self_escalation
    BEFORE UPDATE ON public.profiles
    FOR EACH ROW EXECUTE FUNCTION public.prevent_role_self_escalation();

-- 4.5 Cegah karyawan menyetujui/menolak pengajuan izinnya sendiri
CREATE OR REPLACE FUNCTION public.protect_leave_approval()
RETURNS TRIGGER
LANGUAGE plpgsql
SET search_path = ''
AS $$
BEGIN
    IF current_user IN ('postgres', 'supabase_admin', 'service_role') THEN
        RETURN NEW;
    END IF;

    IF NOT public.is_admin() THEN
        IF NEW.status IS DISTINCT FROM OLD.status THEN
            RAISE EXCEPTION 'Hanya admin yang dapat mengubah status persetujuan izin.';
        END IF;
        IF OLD.status <> 'pending' THEN
            RAISE EXCEPTION 'Pengajuan izin yang sudah diproses tidak dapat diubah.';
        END IF;
    END IF;
    RETURN NEW;
END;
$$;

DROP TRIGGER IF EXISTS trg_protect_leave_approval ON public.leave_requests;
CREATE TRIGGER trg_protect_leave_approval
    BEFORE UPDATE ON public.leave_requests
    FOR EACH ROW EXECUTE FUNCTION public.protect_leave_approval();

-- ============================================================================
-- 5. AKTIFKAN ROW LEVEL SECURITY (RLS) & KEBIJAKAN AKSES
-- ============================================================================

ALTER TABLE public.profiles ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.office_locations ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.attendances ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.leave_requests ENABLE ROW LEVEL SECURITY;

-- 5.1 Policies untuk tabel profiles
DROP POLICY IF EXISTS "profiles_select_own_or_admin" ON public.profiles;
CREATE POLICY "profiles_select_own_or_admin"
    ON public.profiles FOR SELECT
    TO authenticated
    USING (id = (SELECT auth.uid()) OR public.is_admin());

DROP POLICY IF EXISTS "profiles_insert_own" ON public.profiles;
CREATE POLICY "profiles_insert_own"
    ON public.profiles FOR INSERT
    TO authenticated
    WITH CHECK (id = (SELECT auth.uid()) AND role = 'employee');

DROP POLICY IF EXISTS "profiles_update_own_or_admin" ON public.profiles;
CREATE POLICY "profiles_update_own_or_admin"
    ON public.profiles FOR UPDATE
    TO authenticated
    USING (id = (SELECT auth.uid()) OR public.is_admin())
    WITH CHECK (id = (SELECT auth.uid()) OR public.is_admin());

DROP POLICY IF EXISTS "profiles_delete_admin" ON public.profiles;
CREATE POLICY "profiles_delete_admin"
    ON public.profiles FOR DELETE
    TO authenticated
    USING (public.is_admin());

-- 5.2 Policies untuk tabel office_locations
DROP POLICY IF EXISTS "office_locations_select_active_or_admin" ON public.office_locations;
CREATE POLICY "office_locations_select_active_or_admin"
    ON public.office_locations FOR SELECT
    TO authenticated
    USING (is_active = TRUE OR public.is_admin());

DROP POLICY IF EXISTS "office_locations_insert_admin" ON public.office_locations;
CREATE POLICY "office_locations_insert_admin"
    ON public.office_locations FOR INSERT
    TO authenticated
    WITH CHECK (public.is_admin());

DROP POLICY IF EXISTS "office_locations_update_admin" ON public.office_locations;
CREATE POLICY "office_locations_update_admin"
    ON public.office_locations FOR UPDATE
    TO authenticated
    USING (public.is_admin())
    WITH CHECK (public.is_admin());

DROP POLICY IF EXISTS "office_locations_delete_admin" ON public.office_locations;
CREATE POLICY "office_locations_delete_admin"
    ON public.office_locations FOR DELETE
    TO authenticated
    USING (public.is_admin());

-- 5.3 Policies untuk tabel attendances
DROP POLICY IF EXISTS "attendances_select_own_or_admin" ON public.attendances;
CREATE POLICY "attendances_select_own_or_admin"
    ON public.attendances FOR SELECT
    TO authenticated
    USING (user_id = (SELECT auth.uid()) OR public.is_admin());

DROP POLICY IF EXISTS "attendances_insert_own_or_admin" ON public.attendances;
CREATE POLICY "attendances_insert_own_or_admin"
    ON public.attendances FOR INSERT
    TO authenticated
    WITH CHECK (user_id = (SELECT auth.uid()) OR public.is_admin());

DROP POLICY IF EXISTS "attendances_update_own_or_admin" ON public.attendances;
CREATE POLICY "attendances_update_own_or_admin"
    ON public.attendances FOR UPDATE
    TO authenticated
    USING (user_id = (SELECT auth.uid()) OR public.is_admin())
    WITH CHECK (user_id = (SELECT auth.uid()) OR public.is_admin());

DROP POLICY IF EXISTS "attendances_delete_admin" ON public.attendances;
CREATE POLICY "attendances_delete_admin"
    ON public.attendances FOR DELETE
    TO authenticated
    USING (public.is_admin());

-- 5.4 Policies untuk tabel leave_requests
DROP POLICY IF EXISTS "leave_requests_select_own_or_admin" ON public.leave_requests;
CREATE POLICY "leave_requests_select_own_or_admin"
    ON public.leave_requests FOR SELECT
    TO authenticated
    USING (user_id = (SELECT auth.uid()) OR public.is_admin());

DROP POLICY IF EXISTS "leave_requests_insert_own" ON public.leave_requests;
CREATE POLICY "leave_requests_insert_own"
    ON public.leave_requests FOR INSERT
    TO authenticated
    WITH CHECK (user_id = (SELECT auth.uid()) AND status = 'pending');

DROP POLICY IF EXISTS "leave_requests_update_own_pending_or_admin" ON public.leave_requests;
CREATE POLICY "leave_requests_update_own_pending_or_admin"
    ON public.leave_requests FOR UPDATE
    TO authenticated
    USING ((user_id = (SELECT auth.uid()) AND status = 'pending') OR public.is_admin())
    WITH CHECK ((user_id = (SELECT auth.uid()) AND status = 'pending') OR public.is_admin());

DROP POLICY IF EXISTS "leave_requests_delete_own_pending_or_admin" ON public.leave_requests;
CREATE POLICY "leave_requests_delete_own_pending_or_admin"
    ON public.leave_requests FOR DELETE
    TO authenticated
    USING ((user_id = (SELECT auth.uid()) AND status = 'pending') OR public.is_admin());

-- ============================================================================
-- 6. STORAGE BUCKETS & KEBIJAKAN RLS STORAGE
-- Bucket diset PRIVATE (public = false) demi privasi data biometrik wajah.
-- Format path file wajib: "<user_id>/<nama_file>.jpg"
-- ============================================================================

INSERT INTO storage.buckets (id, name, public, file_size_limit, allowed_mime_types)
VALUES
    ('face-avatars', 'face-avatars', FALSE, 5242880, ARRAY['image/jpeg', 'image/png', 'image/webp']),
    ('attendance-photos', 'attendance-photos', FALSE, 5242880, ARRAY['image/jpeg', 'image/png', 'image/webp'])
ON CONFLICT (id) DO UPDATE SET
    public = EXCLUDED.public,
    file_size_limit = EXCLUDED.file_size_limit,
    allowed_mime_types = EXCLUDED.allowed_mime_types;

-- Policy Storage: face-avatars
DROP POLICY IF EXISTS "face_avatars_select_own_or_admin" ON storage.objects;
CREATE POLICY "face_avatars_select_own_or_admin"
    ON storage.objects FOR SELECT
    TO authenticated
    USING (
        bucket_id = 'face-avatars'
        AND ((storage.foldername(name))[1] = (SELECT auth.uid())::TEXT OR public.is_admin())
    );

DROP POLICY IF EXISTS "face_avatars_insert_own" ON storage.objects;
CREATE POLICY "face_avatars_insert_own"
    ON storage.objects FOR INSERT
    TO authenticated
    WITH CHECK (
        bucket_id = 'face-avatars'
        AND (storage.foldername(name))[1] = (SELECT auth.uid())::TEXT
    );

DROP POLICY IF EXISTS "face_avatars_update_own" ON storage.objects;
CREATE POLICY "face_avatars_update_own"
    ON storage.objects FOR UPDATE
    TO authenticated
    USING (
        bucket_id = 'face-avatars'
        AND (storage.foldername(name))[1] = (SELECT auth.uid())::TEXT
    )
    WITH CHECK (
        bucket_id = 'face-avatars'
        AND (storage.foldername(name))[1] = (SELECT auth.uid())::TEXT
    );

DROP POLICY IF EXISTS "face_avatars_delete_own_or_admin" ON storage.objects;
CREATE POLICY "face_avatars_delete_own_or_admin"
    ON storage.objects FOR DELETE
    TO authenticated
    USING (
        bucket_id = 'face-avatars'
        AND ((storage.foldername(name))[1] = (SELECT auth.uid())::TEXT OR public.is_admin())
    );

-- Policy Storage: attendance-photos
DROP POLICY IF EXISTS "attendance_photos_select_own_or_admin" ON storage.objects;
CREATE POLICY "attendance_photos_select_own_or_admin"
    ON storage.objects FOR SELECT
    TO authenticated
    USING (
        bucket_id = 'attendance-photos'
        AND ((storage.foldername(name))[1] = (SELECT auth.uid())::TEXT OR public.is_admin())
    );

DROP POLICY IF EXISTS "attendance_photos_insert_own" ON storage.objects;
CREATE POLICY "attendance_photos_insert_own"
    ON storage.objects FOR INSERT
    TO authenticated
    WITH CHECK (
        bucket_id = 'attendance-photos'
        AND (storage.foldername(name))[1] = (SELECT auth.uid())::TEXT
    );

DROP POLICY IF EXISTS "attendance_photos_delete_admin" ON storage.objects;
CREATE POLICY "attendance_photos_delete_admin"
    ON storage.objects FOR DELETE
    TO authenticated
    USING (
        bucket_id = 'attendance-photos'
        AND public.is_admin()
    );

-- ============================================================================
-- 7. DATA AWAL (CONTOH LOKASI SEKOLAH - WAJIB SESUAIKAN KOORDINAT ASLI!)
-- ============================================================================

INSERT INTO public.office_locations (name, latitude, longitude, radius_meters, is_active)
SELECT 'SD Islam At-Tamam', -6.2088, 106.8456, 100, TRUE
WHERE NOT EXISTS (SELECT 1 FROM public.office_locations WHERE name = 'SD Islam At-Tamam');

-- Untuk menjadikan akun tertentu sebagai Admin, jalankan query berikut secara manual
-- setelah akun tersebut mendaftar (ganti email dengan email admin Anda):
-- UPDATE public.profiles
-- SET role = 'admin'
-- WHERE id = (SELECT id FROM auth.users WHERE email = 'admin@sdiattamam.sch.id');

-- ============================================================================
-- 8. TABEL JADWAL & ATURAN JAM KERJA (ABSEN MASUK, TOLERANSI & PULANG)
-- ============================================================================

CREATE TABLE IF NOT EXISTS public.work_schedules (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    label TEXT NOT NULL DEFAULT 'Jadwal Utama',
    clock_in_open_time TEXT NOT NULL DEFAULT '06:00',
    clock_in_close_time TEXT NOT NULL DEFAULT '09:00',
    work_start_time TEXT NOT NULL DEFAULT '07:00',
    late_tolerance_minutes INT NOT NULL DEFAULT 15 CHECK (late_tolerance_minutes BETWEEN 0 AND 180),
    work_end_time TEXT NOT NULL DEFAULT '14:00',
    clock_out_open_time TEXT NOT NULL DEFAULT '13:00',
    clock_out_close_time TEXT NOT NULL DEFAULT '18:00',
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

DROP TRIGGER IF EXISTS trg_work_schedules_updated_at ON public.work_schedules;
CREATE TRIGGER trg_work_schedules_updated_at
    BEFORE UPDATE ON public.work_schedules
    FOR EACH ROW EXECUTE FUNCTION public.set_updated_at();

ALTER TABLE public.work_schedules ENABLE ROW LEVEL SECURITY;

DROP POLICY IF EXISTS "work_schedules_select_authenticated" ON public.work_schedules;
CREATE POLICY "work_schedules_select_authenticated"
    ON public.work_schedules FOR SELECT
    TO authenticated
    USING (TRUE);

DROP POLICY IF EXISTS "work_schedules_insert_admin" ON public.work_schedules;
CREATE POLICY "work_schedules_insert_admin"
    ON public.work_schedules FOR INSERT
    TO authenticated
    WITH CHECK (public.is_admin());

DROP POLICY IF EXISTS "work_schedules_update_admin" ON public.work_schedules;
CREATE POLICY "work_schedules_update_admin"
    ON public.work_schedules FOR UPDATE
    TO authenticated
    USING (public.is_admin())
    WITH CHECK (public.is_admin());

DROP POLICY IF EXISTS "work_schedules_delete_admin" ON public.work_schedules;
CREATE POLICY "work_schedules_delete_admin"
    ON public.work_schedules FOR DELETE
    TO authenticated
    USING (public.is_admin());

INSERT INTO public.work_schedules (
    label,
    clock_in_open_time,
    clock_in_close_time,
    work_start_time,
    late_tolerance_minutes,
    work_end_time,
    clock_out_open_time,
    clock_out_close_time
)
SELECT 'Jadwal Utama', '06:00', '09:00', '07:00', 15, '14:00', '13:00', '18:00'
WHERE NOT EXISTS (SELECT 1 FROM public.work_schedules);

