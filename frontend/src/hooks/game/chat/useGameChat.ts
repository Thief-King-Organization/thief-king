import { useEffect, useRef, useState } from "react";
import type { Client } from "@stomp/stompjs";
import { useGameChatNotification } from "./useGameChatNotification";

export type ChatMessage = {
    gameId: number;
    alias: string;
    message: string;
    timestamp?: string;
};

type UseGameChatParams = {
    gameId: number;
    alias: string;
    stompClient: Client | null;
};

const CLOSE_ANIMATION_MS = 180;
const AUTO_SCROLL_THRESHOLD = 24;
const MAX_MESSAGE_LENGTH = 255;

export function useGameChat({
    gameId,
    alias,
    stompClient,
}: UseGameChatParams) {
    const [messages, setMessages] = useState<ChatMessage[]>([]);
    const [input, setInput] = useState("");
    const [isOpen, setIsOpen] = useState(false);
    const [isClosing, setIsClosing] = useState(false);

    const messagesEndRef = useRef<HTMLDivElement | null>(null);
    const messagesContainerRef = useRef<HTMLDivElement | null>(null);
    const shouldAutoScrollRef = useRef(true);

    const {
        unreadCount,
        notifyNewMessage,
        resetUnreadCount,
        getUnreadLabel,
    } = useGameChatNotification();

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
                    notifyNewMessage();
                }
            }
        );

        return () => subscription.unsubscribe();
    }, [gameId, stompClient, alias, isOpen, notifyNewMessage]);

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

    function sendMessage() {
        const trimmed = input.trim();

        if (!trimmed || trimmed.length > MAX_MESSAGE_LENGTH || !stompClient?.connected) {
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

    function openChat() {
        setIsOpen(true);
        resetUnreadCount();
    }

    function closeChat() {
        setIsClosing(true);

        window.setTimeout(() => {
            setIsOpen(false);
            setIsClosing(false);
        }, CLOSE_ANIMATION_MS);
    }

    function handleMessagesScroll() {
        const container = messagesContainerRef.current;

        if (!container) {
            return;
        }

        const distanceFromBottom =
            container.scrollHeight -
            container.scrollTop -
            container.clientHeight;

        shouldAutoScrollRef.current =
            distanceFromBottom < AUTO_SCROLL_THRESHOLD;
    }

    return {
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
        isConnected: Boolean(stompClient?.connected),
        maxMessageLength: MAX_MESSAGE_LENGTH,
    };
}

function formatRelativeTime(timestamp?: string): string {
    if (!timestamp) {
        return "";
    }

    const diffSeconds = Math.floor(
        (Date.now() - new Date(timestamp).getTime()) / 1000
    );

    if (diffSeconds < 10) {
        return "ahora";
    }

    if (diffSeconds < 60) {
        return "hace unos segundos";
    }

    const diffMinutes = Math.floor(diffSeconds / 60);

    if (diffMinutes < 60) {
        return diffMinutes === 1
            ? "hace 1 min"
            : `hace ${diffMinutes} min`;
    }

    const diffHours = Math.floor(diffMinutes / 60);

    return diffHours === 1
        ? "hace 1 h"
        : `hace ${diffHours} h`;
}