import React, { useEffect } from 'react';
import '../styles/modal.css';

interface ModalProps {
    isOpen: boolean;
    title: string;
    onConfirm: () => void;
    onCancel: () => void;
    confirmText?: string;
    cancelText?: string; // Si viene vacío, ocultaremos el botón
    variant?: 'danger' | 'standard';
    children: React.ReactNode;
}

export const Modal: React.FC<ModalProps> = ({ 
    isOpen, 
    title, 
    onConfirm, 
    onCancel, 
    confirmText = "Aceptar", 
    cancelText = "Cancelar",
    variant = 'standard',
    children 
}) => {
    
    useEffect(() => {
        const handleEsc = (e: KeyboardEvent) => {
            if (e.key === 'Escape') onCancel();
        };
        if (isOpen) globalThis.addEventListener('keydown', handleEsc);
        return () => globalThis.removeEventListener('keydown', handleEsc);
    }, [isOpen, onCancel]);

    if (!isOpen) return null;

    return (
        <div className="modal-overlay">
            <button 
                className="modal-backdrop-btn" 
                onClick={onCancel}
                aria-label="Cerrar modal al hacer clic en el fondo"
                tabIndex={-1}
            />

            <div className={`modal-content ${variant}`}>
                <h3 className={`modal-title ${variant}`}>{title}</h3>
                
                <div className="modal-body">
                    {children}
                </div>

                <div className="modal-actions">
                    {cancelText && (
                        <button 
                            className="action-btn secondary" 
                            onClick={onCancel}
                        >
                            {cancelText}
                        </button>
                    )}
                    
                    <button 
                        className={`action-btn primary ${variant}`} 
                        onClick={onConfirm}
                    >
                        {confirmText}
                    </button>
                </div>
            </div>
        </div>
    );
};