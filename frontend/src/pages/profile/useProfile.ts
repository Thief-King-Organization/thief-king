// src/hooks/useProfile.ts
import { useState, useEffect, useMemo } from "react";
import { useAuth } from "../../auth/useAuth";
import { 
    updateProfile, 
    changePassword,
    deleteAccount, 
    type UpdateProfileRequest, 
    type ChangePasswordRequest 
} from "../../services/auth";

export type ProfileMode = 'VIEW' | 'EDIT' | 'PASSWORD';

type ApiError = {
    message?: string;
    errors?: Record<string, string>;
};

export function useProfile() {
    const { user, updateUser, logout } = useAuth();

    type ToastMsg = { type: 'success' | 'error'; text: string; hide?: boolean };
    const [mode, setMode] = useState<ProfileMode>('VIEW');
    const [loading, setLoading] = useState(false);
    const [msg, setMsg] = useState<ToastMsg | null>(null);
    const [fieldErrors, setFieldErrors] = useState<Record<string, string>>({});
    const [showDeleteWarning, setShowDeleteWarning] = useState(false);
    const [showEmailWarning, setShowEmailWarning] = useState(false);

    const [profileForm, setProfileForm] = useState<UpdateProfileRequest>({
        nombre: "", apellidos: "", email: "", alias: ""
    });

    const [passForm, setPassForm] = useState<ChangePasswordRequest>({
        oldPassword: "", newPassword: "", confirmPassword: ""
    });

    const showToast = (m: Omit<ToastMsg, 'hide'>, totalMs = 2200) => {
        setMsg({ ...m, hide: false });
        setTimeout(() => {
            setMsg(prev => (prev ? { ...prev, hide: true } : null));
        }, Math.max(0, totalMs - 400));

        setTimeout(() => {
            setMsg(null);
        }, totalMs);
    };

    useEffect(() => {
        if (user) {
            setProfileForm({
                nombre: user.nombre,
                apellidos: user.apellidos,
                email: user.email,
                alias: user.alias
            });
        }
    }, [user]);

    const handleUpdate = async (e: React.FormEvent) => {
        e.preventDefault();
        setMsg(null);
        setFieldErrors({});

        if (user && profileForm.email !== user.email) {
            setShowEmailWarning(true);
            return; 
        }

        await executeUpdate();
    };

    const executeUpdate = async () => {
        setLoading(true);
        setShowEmailWarning(false); 

        try {
            const updatedUser = await updateProfile(profileForm);
            const emailChanged = user?.email !== updatedUser.email;

            if (emailChanged) {
                globalThis.dispatchEvent(new Event("auth:logout"));
            } else {
                updateUser(updatedUser);
                showToast({ type: 'success', text: 'Datos actualizados en el gremio.' });
                setTimeout(() => setMode('VIEW'), 1500);
            }

        } catch (error: unknown) {
            const apiError = error as ApiError;
            if (apiError.errors) setFieldErrors(apiError.errors);
            showToast({ type: 'error', text: apiError.message || 'Error al actualizar.' });
        } finally {
            setLoading(false);
        }
    };

    const handleChangePass = async () => {
        setLoading(true); setMsg(null); setFieldErrors({});
        
        if (passForm.newPassword !== passForm.confirmPassword) {
            showToast({ type: 'error', text: 'Las nuevas claves no coinciden.' });
            setLoading(false);
            return;
        }

        try {
            await changePassword(passForm);
            showToast({ type: 'success', text: 'Cifrado de seguridad renovado.' });
            setPassForm({ oldPassword: "", newPassword: "", confirmPassword: "" });
            setTimeout(() => setMode('VIEW'), 1500);
        } catch (error: unknown) {
            const apiError = error as ApiError;
            if (apiError.errors) setFieldErrors(apiError.errors);
            showToast({ type: 'error', text: apiError.message || 'Error al cambiar clave.' });
        } finally {
            setLoading(false);
        }
    };

    const handleDeleteAccount = async () => {
        setLoading(true);
        try {
            await deleteAccount();
            showToast({ type: 'success', text: 'Cuenta eliminada con éxito.' });
            logout();
        } catch (error: unknown) {
            const apiError = error as ApiError;
            showToast({ type: 'error', text: apiError.message || 'Error al eliminar la cuenta.' });
        } finally {
            setLoading(false);
            setShowDeleteWarning(false);
        }
    };

    const hasChanges = useMemo(() => {
        if (!user) return false;

        if (mode === 'EDIT') {
            return (
                profileForm.nombre !== user.nombre ||
                profileForm.apellidos !== user.apellidos ||
                profileForm.email !== user.email ||
                profileForm.alias !== user.alias
            );
        }

        if (mode === 'PASSWORD') {
            return (
                passForm.oldPassword.length > 0 ||
                passForm.newPassword.length > 0 ||
                passForm.confirmPassword.length > 0
            );
        }

        return false;
    }, [user, mode, profileForm, passForm]);

    return {
        user, 
        mode, 
        setMode, 
        loading, 
        msg, 
        fieldErrors,
        profileForm, 
        setProfileForm, 
        passForm, 
        setPassForm,
        
        handleUpdate,
        handleChangePass,
        
        showEmailWarning,
        setShowEmailWarning,
        executeUpdate,
        hasChanges,

        showDeleteWarning,
        setShowDeleteWarning,
        handleDeleteAccount,
    };
}