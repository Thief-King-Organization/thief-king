import { useState } from "react";
import { EyeIcon } from "../assets/EyeIcon";
import { EyeOffIcon } from "../assets/EyeOffIcon";

interface PasswordInputProps {
    value: string;
    onChange: (e: React.ChangeEvent<HTMLInputElement>) => void;
    placeholder?: string;
    id?: string;
    name?: string;
    autoComplete?: string;
    className?: string;
}

export const PasswordInput = ({
    value,
    onChange,
    placeholder,
    id,
    name,
    autoComplete,
    className,
}: PasswordInputProps) => {
    const [showPassword, setShowPassword] = useState(false);

    return (
        <div className="input-group password-input-group">
            <input
                type={showPassword ? "text" : "password"}
                value={value}
                onChange={onChange}
                placeholder={placeholder}
                id={id}
                name={name}
                autoComplete={autoComplete}
                className={className}
            />
            <button
                type="button"
                className="password-toggle-btn"
                onClick={() => setShowPassword((prev) => !prev)}
                aria-label={showPassword ? "Ocultar contraseña" : "Mostrar contraseña"}
                aria-pressed={showPassword}
            >
                {showPassword ? <EyeOffIcon /> : <EyeIcon />}
            </button>
        </div>
    );
};
