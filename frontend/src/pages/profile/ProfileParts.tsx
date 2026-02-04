import React from 'react';
import type { UpdateProfileRequest, ChangePasswordRequest, ProfileResponse } from '../../services/auth';
import type { ProfileMode } from './useProfile';

// --- AVATAR Y RANGO ---

// Solución al SonarQube S3358 (Ternario anidado)
const RANK_LABELS: Record<ProfileMode, string> = {
    'VIEW': 'Ladrón Novato',
    'EDIT': 'Modificando Registro',
    'PASSWORD': 'Protocolo de Seguridad'
};

interface HeaderProps {
    alias?: string;
    mode: ProfileMode;
}

export const ProfileHeaderInfo: React.FC<HeaderProps> = ({ alias, mode }) => (
    <div className="avatar-section">
        <div className="avatar-frame">
            <span className="avatar-letter">{alias?.[0] || 'T'}</span>
        </div>
        <h2 className="alias-display">{alias}</h2>
        <span className="rank-label">
            {RANK_LABELS[mode]} 
        </span>
    </div>
);

// --- VISTA DE SOLO LECTURA ---

interface ViewProps {
    user: ProfileResponse | null; // Tipado correcto en lugar de 'any'
}

export const ProfileViewMode: React.FC<ViewProps> = ({ user }) => (
    <div className="info-parchment">
        <div className="info-field">
            <span>Nombre Real</span>
            <p>{user?.nombre} {user?.apellidos}</p>
        </div>
        <div className="info-field">
            <span>Contacto (Email)</span>
            <p>{user?.email}</p>
        </div>
    </div>
);

// --- FORMULARIO DE EDICIÓN ---

interface EditProps {
    form: UpdateProfileRequest;
    setForm: (f: UpdateProfileRequest) => void;
    errors: Record<string, string>;
}

export const ProfileEditMode: React.FC<EditProps> = ({ form, setForm, errors }) => (
    <div className="info-parchment editable">
        <div className="info-field">
            <span>Alias (Cifrado)</span>
            <input className="guild-input" value={form.alias} 
                    onChange={e => setForm({...form, alias: e.target.value})} />
            {errors.alias && <span className="error-text">{errors.alias}</span>}
        </div>
        <div className="info-field">
            <span>Nombre</span>
            <input className="guild-input" value={form.nombre} 
                    onChange={e => setForm({...form, nombre: e.target.value})} />
            {errors.nombre && <span className="error-text">{errors.nombre}</span>}
        </div>
        <div className="info-field">
            <span>Apellidos</span>
            <input className="guild-input" value={form.apellidos} 
                    onChange={e => setForm({...form, apellidos: e.target.value})} />
        </div>
        <div className="info-field">
            <span>Email</span>
            <input className="guild-input" value={form.email} 
                    onChange={e => setForm({...form, email: e.target.value})} />
            {errors.email && <span className="error-text">{errors.email}</span>}
        </div>
    </div>
);

// --- FORMULARIO DE PASSWORD ---

interface PassProps {
    form: ChangePasswordRequest; // Tipado estricto
    setForm: (f: ChangePasswordRequest) => void;
    errors: Record<string, string>;
}

export const ProfilePassMode: React.FC<PassProps> = ({ form, setForm, errors }) => (
    <div className="info-parchment editable">
        <div className="info-field">
            <span>Clave Actual</span>
            <input type="password" className="guild-input" value={form.oldPassword} 
                    onChange={e => setForm({...form, oldPassword: e.target.value})} />
        </div>
        <div className="info-field">
            <span>Nueva Clave</span>
            <input type="password" className="guild-input" value={form.newPassword} 
                    onChange={e => setForm({...form, newPassword: e.target.value})} />
            {errors.newPassword && <span className="error-text">{errors.newPassword}</span>}
        </div>
        <div className="info-field">
            <span>Confirmar</span>
            <input type="password" className="guild-input" value={form.confirmPassword} 
                    onChange={e => setForm({...form, confirmPassword: e.target.value})} />
        </div>
    </div>
);