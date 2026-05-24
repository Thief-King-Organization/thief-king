import { useEffect, useRef, useState } from "react";
import type { Client } from "@stomp/stompjs";

import "../styles/game-chat.css";

type ChatMessage = {
    gameId: number;
    alias: string;
    message: string;
    timestamp?: string;
};

interface Props {
    gameId: number;
    alias: string;
    stompClient: Client | null;
}

const MAX_UNREAD_MESSAGES = 99;

export default function GameChat({ gameId, alias, stompClient }: Props) {
    const [messages, setMessages] = useState<ChatMessage[]>([]);
    const [input, setInput] = useState("");
    const messagesEndRef = useRef<HTMLDivElement | null>(null);
    const [isOpen, setIsOpen] = useState(false);
    const [isClosing, setIsClosing] = useState(false);

    const messagesContainerRef = useRef<HTMLDivElement | null>(null);
    const shouldAutoScrollRef = useRef(true);

    const [unreadCount, setUnreadCount] = useState(0);
    const notificationAudioRef = useRef<HTMLAudioElement | null>(null);

    useEffect(() => {
        if (!stompClient?.connected) {
            return;
        }

        const subscription = stompClient.subscribe(
            `/topic/game/${gameId}/chat`,
            (frame) => {
                const body = JSON.parse(frame.body) as ChatMessage;

                setMessages((current) => [...current, body]);

                const isOwnMessage = body.alias === alias;

                if (!isOpen && !isOwnMessage) {

                    setUnreadCount((current) =>
                        Math.min(current + 1, MAX_UNREAD_MESSAGES + 1)
                    );

                    const audio = notificationAudioRef.current;

                    if (audio) {

                        audio.currentTime = 0;

                        audio.volume = 0.08;

                        audio.play()
                            .catch((error) => {
                                console.error(
                                    "No se pudo reproducir el sonido:",
                                    error
                                );
                            });
                    }
                }
            }
        );

        return () => subscription.unsubscribe();
    }, [gameId, stompClient, alias, isOpen]);

    useEffect(() => {
        if (!shouldAutoScrollRef.current) {
            return;
        }

        messagesEndRef.current?.scrollIntoView({
            behavior: "smooth",
        });
    }, [messages]);

    useEffect(() => {
        if (!isOpen) {
            return;
        }

        window.setTimeout(() => {
            messagesEndRef.current?.scrollIntoView({
                behavior: "auto",
            });
        }, 0);
    }, [isOpen]);

    useEffect(() => {
        notificationAudioRef.current = new Audio("/sounds/chat_notification.wav");
    }, []);

    function sendMessage() {
        const trimmed = input.trim();

        if (!trimmed || trimmed.length > 255 || !stompClient?.connected) {
            return;
        }

        stompClient.publish({
            destination: `/app/game/${gameId}/chat`,
            body: JSON.stringify({
                gameId,
                alias,
                message: trimmed,
            }),
        });

        setInput("");
    }

    function closeChat() {
        setIsClosing(true);

        window.setTimeout(() => {
            setIsOpen(false);
            setIsClosing(false);
        }, 180);
    }

    return (
        <aside className={`game-chat-widget ${isOpen ? "open" : "closed"}`}>
            {isOpen && (
                  <div className={`game-chat ${isClosing ? "closing" : ""}`}>
                    <div className="game-chat-header">
                        <span>CHAT DEL GOLPE</span>

                        <button
                            type="button"
                            className="game-chat-close"
                            onClick={closeChat}
                        >
                            ×
                        </button>
                    </div>

                    <div
                        ref={messagesContainerRef}
                        className="game-chat-messages"
                        onScroll={() => {
                            const container = messagesContainerRef.current;

                            if (!container) {
                                return;
                            }

                            const distanceFromBottom =
                                container.scrollHeight - container.scrollTop - container.clientHeight;

                            shouldAutoScrollRef.current = distanceFromBottom < 24;
                        }}
                    >
                        {messages.map((msg, index) => {
                            const isOwn = msg.alias === alias;

                            return (
                                <div
                                    key={`${msg.alias}-${msg.timestamp ?? index}`}
                                    className={`game-chat-message ${isOwn ? "own" : ""}`}
                                >
                                    <div className="game-chat-meta">

                                        <span className="game-chat-alias">
                                            {isOwn ? "Tú" : msg.alias}
                                        </span>

                                        <span className="game-chat-time">
                                            {formatRelativeTime(msg.timestamp)}
                                        </span>

                                    </div>

                                    <span className="game-chat-text">
                                        {msg.message}
                                    </span>
                                </div>
                            );
                        })}

                        <div ref={messagesEndRef} />
                    </div>

                    <div className="game-chat-input-area">
                        <input
                            type="text"
                            value={input}
                            maxLength={255}
                            placeholder="Escribe un mensaje..."
                            className="game-chat-input"
                            onChange={(e) => setInput(e.target.value)}
                            onKeyDown={(e) => {
                                if (e.key === "Enter") {
                                    sendMessage();
                                }
                            }}
                        />

                        <button
                            type="button"
                            className="game-chat-send"
                            onClick={sendMessage}
                            disabled={!input.trim() || !stompClient?.connected}
                        >
                            ➤
                        </button>
                    </div>

                    <div className="game-chat-counter">{input.length}/255</div>
                </div>
            )}

            {!isOpen && (
                <button
                    type="button"
                    className="game-chat-toggle"
                    onClick={() => {
                      setIsOpen(true);
                      setUnreadCount(0);
                    }}
                >
                    💬
                    <span>Chat</span>
                    {unreadCount > 0 && (
                        <span className="game-chat-unread-badge">
                            {unreadCount > MAX_UNREAD_MESSAGES ? "+99" : unreadCount}
                        </span>
                    )}
                </button>
            )}
        </aside>
    );
}

function formatRelativeTime(timestamp?: string): string {
    if (!timestamp) return "";

    const diffSeconds = Math.floor(
        (Date.now() - new Date(timestamp).getTime()) / 1000
    );

    if (diffSeconds < 10) return "ahora";
    if (diffSeconds < 60) return "hace unos segundos";

    const diffMinutes = Math.floor(diffSeconds / 60);

    if (diffMinutes < 60) {
        return diffMinutes === 1 ? "hace 1 min" : `hace ${diffMinutes} min`;
    }

    const diffHours = Math.floor(diffMinutes / 60);

    return diffHours === 1 ? "hace 1 h" : `hace ${diffHours} h`;
}