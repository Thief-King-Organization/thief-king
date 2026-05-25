import type { Client } from "@stomp/stompjs";
import { useGameChat } from "../hooks/game/chat/useGameChat";

import "../styles/game-chat.css";

interface Props {
    gameId: number;
    alias: string;
    stompClient: Client | null;
}

export default function GameChat({ gameId, alias, stompClient }: Props) {
    const {
        messages,
        input,
        setInput,
        isOpen,
        isClosing,
        unreadCount,
        messagesEndRef,
        messagesContainerRef,
        sendMessage,
        openChat,
        closeChat,
        handleMessagesScroll,
        getUnreadLabel,
        formatRelativeTime,
        isConnected,
        maxMessageLength,
    } = useGameChat({
        gameId,
        alias,
        stompClient,
    });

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
                        onScroll={handleMessagesScroll}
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
                            maxLength={maxMessageLength}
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
                            disabled={!input.trim() || !isConnected}
                        >
                            ➤
                        </button>
                    </div>

                    <div className="game-chat-counter">
                        {input.length}/{maxMessageLength}
                    </div>
                </div>
            )}

            {!isOpen && (
                <button
                    type="button"
                    className="game-chat-toggle"
                    onClick={openChat}
                >
                    💬
                    <span>Chat</span>

                    {unreadCount > 0 && (
                        <span className="game-chat-unread-badge">
                            {getUnreadLabel()}
                        </span>
                    )}
                </button>
            )}
        </aside>
    );
}