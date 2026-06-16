import { useCallback, useEffect, useRef, useState } from "react";
import { useBackgroundMusic } from "../../../hooks/useBackgroundMusic";

const MAX_UNREAD_MESSAGES = 99;
const CHAT_NOTIFICATION_SOUND_PATH = "/sounds/effects/chat_notification.wav";
const CHAT_NOTIFICATION_VOLUME = 0.08;

export function useGameChatNotification() {
    const [unreadCount, setUnreadCount] = useState(0);
    const notificationAudioRef = useRef<HTMLAudioElement | null>(null);
    const { masterVolume, isMuted, duck, restore } = useBackgroundMusic();

    useEffect(() => {
        notificationAudioRef.current = new Audio(CHAT_NOTIFICATION_SOUND_PATH);
    }, []);

    const notifyNewMessage = useCallback(() => {
        setUnreadCount((current) =>
            Math.min(current + 1, MAX_UNREAD_MESSAGES + 1)
        );

        const audio = notificationAudioRef.current;

        if (!audio) {
            return;
        }

        duck();

        audio.currentTime = 0;
        audio.volume = isMuted ? 0 : masterVolume * CHAT_NOTIFICATION_VOLUME;

        audio.play().catch((error) => {
            console.error("No se pudo reproducir el sonido:", error);
        });

        setTimeout(() => {
            restore();
        }, 1000);
    }, [masterVolume, isMuted, duck, restore]);

    const resetUnreadCount = useCallback(() => {
        setUnreadCount(0);
    }, []);

    const getUnreadLabel = useCallback(() => {
        return unreadCount > MAX_UNREAD_MESSAGES
            ? "+99"
            : unreadCount.toString();
    }, [unreadCount]);

    return {
        unreadCount,
        notifyNewMessage,
        resetUnreadCount,
        getUnreadLabel,
    };
}