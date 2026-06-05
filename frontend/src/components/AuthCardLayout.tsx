import React from 'react';
import '../styles/auth.css';

interface AuthCardLayoutProps {
    children: React.ReactNode;
    title: string;
}

const AuthCardLayout: React.FC<AuthCardLayoutProps> = ({ children, title }) => {
    return (
        <div className="card-scene">
            <div className="card-container tarot-card-enter">
                <div className="game-logo-container">
                    <h1 className="game-logo-text">Thief King</h1>
                    <div className="logo-underline"></div>
                </div>
                <div className="card-content">
                    <h2 className="auth-title">{title}</h2>
                    {children}
                </div>
                <div className="card-corner top-left"></div>
                <div className="card-corner top-right"></div>
                <div className="card-corner bottom-left"></div>
                <div className="card-corner bottom-right"></div>
            </div>
        </div>
    );
};

export default AuthCardLayout;