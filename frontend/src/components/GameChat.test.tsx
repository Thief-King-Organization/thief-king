import { beforeEach, describe, expect, it, vi } from "vitest";
import { fireEvent, render, screen } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import type { Client } from "@stomp/stompjs";
import GameChat from "./GameChat";
import type { ChatMessage } from "../hooks/game/chat/useGameChat";

type ChatState = {
  messages: ChatMessage[];
  input: string;
  isOpen: boolean;
  isClosing: boolean;
  unreadCount: number;
  isConnected: boolean;
};

const chat = vi.hoisted(() => ({
  state: {} as ChatState,
  useGameChat: vi.fn(),
  setInput: vi.fn(),
  sendMessage: vi.fn(),
  openChat: vi.fn(),
  closeChat: vi.fn(),
  handleMessagesScroll: vi.fn(),
  getUnreadLabel: vi.fn(),
  formatRelativeTime: vi.fn(),
}));

vi.mock("../hooks/game/chat/useGameChat", () => ({
  useGameChat: chat.useGameChat,
}));

const stompClient = { connected: true } as unknown as Client;

function defaultState(): ChatState {
  return {
    messages: [],
    input: "",
    isOpen: false,
    isClosing: false,
    unreadCount: 0,
    isConnected: true,
  };
}

describe("GameChat", () => {
  beforeEach(() => {
    vi.resetAllMocks();
    chat.state = defaultState();
    chat.getUnreadLabel.mockReturnValue("3");
    chat.formatRelativeTime.mockImplementation((ts?: string) => (ts ? `hace ${ts}` : ""));
    chat.useGameChat.mockImplementation(() => ({
      ...chat.state,
      setInput: chat.setInput,
      sendMessage: chat.sendMessage,
      openChat: chat.openChat,
      closeChat: chat.closeChat,
      handleMessagesScroll: chat.handleMessagesScroll,
      getUnreadLabel: chat.getUnreadLabel,
      formatRelativeTime: chat.formatRelativeTime,
      messagesEndRef: { current: null },
      messagesContainerRef: { current: null },
      maxMessageLength: 255,
    }));
  });

  it("passes the game, alias and client to useGameChat", () => {
    render(<GameChat gameId={9} alias="ana" stompClient={stompClient} />);
    expect(chat.useGameChat).toHaveBeenCalledWith({ gameId: 9, alias: "ana", stompClient });
  });

  it("shows only the toggle when closed and opens on click", async () => {
    const user = userEvent.setup({ delay: null });
    render(<GameChat gameId={1} alias="ana" stompClient={null} />);

    expect(screen.queryByText("CHAT DEL GOLPE")).not.toBeInTheDocument();
    expect(screen.queryByText("3")).not.toBeInTheDocument();

    await user.click(screen.getByRole("button", { name: /Chat/ }));
    expect(chat.openChat).toHaveBeenCalledTimes(1);
  });

  it("shows the unread badge label when there are unread messages", () => {
    chat.state.unreadCount = 3;
    render(<GameChat gameId={1} alias="ana" stompClient={null} />);
    expect(screen.getByRole("button", { name: /Chat/ })).toHaveTextContent("3");
    expect(chat.getUnreadLabel).toHaveBeenCalled();
  });

  it("lists messages marking own ones as 'Tú' with relative time", () => {
    chat.state.isOpen = true;
    chat.state.messages = [
      { gameId: 1, alias: "ana", message: "hola", timestamp: "1m" },
      { gameId: 1, alias: "bob", message: "qué tal", timestamp: "2m" },
    ];
    render(<GameChat gameId={1} alias="ana" stompClient={null} />);

    expect(screen.getByText("CHAT DEL GOLPE")).toBeInTheDocument();
    expect(screen.getByText("Tú")).toBeInTheDocument();
    expect(screen.getByText("bob")).toBeInTheDocument();
    expect(screen.queryByText("ana")).not.toBeInTheDocument();
    expect(screen.getByText("hola")).toBeInTheDocument();
    expect(screen.getByText("qué tal")).toBeInTheDocument();
    expect(screen.getByText("hace 1m")).toBeInTheDocument();
    expect(screen.getByText("hace 2m")).toBeInTheDocument();
    expect(screen.queryByRole("button", { name: /Chat/ })).not.toBeInTheDocument();
  });

  it("forwards typing, Enter and send to the hook", async () => {
    const user = userEvent.setup({ delay: null });
    chat.state.isOpen = true;
    chat.state.input = "hey";
    render(<GameChat gameId={1} alias="ana" stompClient={null} />);

    const input = screen.getByPlaceholderText("Escribe un mensaje...");
    expect(input).toHaveValue("hey");
    expect(input).toHaveAttribute("maxLength", "255");
    expect(screen.getByText("3/255")).toBeInTheDocument();

    await user.type(input, "!");
    expect(chat.setInput).toHaveBeenLastCalledWith("hey!");

    await user.keyboard("{Enter}");
    expect(chat.sendMessage).toHaveBeenCalledTimes(1);

    await user.click(screen.getByRole("button", { name: "➤" }));
    expect(chat.sendMessage).toHaveBeenCalledTimes(2);
  });

  it("forwards scroll and close", async () => {
    const user = userEvent.setup({ delay: null });
    chat.state.isOpen = true;
    chat.state.messages = [{ gameId: 1, alias: "bob", message: "m" }];
    render(<GameChat gameId={1} alias="ana" stompClient={null} />);

    const list = screen.getByText("m").closest(".game-chat-messages") as HTMLElement;
    fireEvent.scroll(list);
    expect(chat.handleMessagesScroll).toHaveBeenCalledTimes(1);

    await user.click(screen.getByRole("button", { name: "×" }));
    expect(chat.closeChat).toHaveBeenCalledTimes(1);
  });

  it.each([
    ["the input is blank", "   ", true],
    ["the client is disconnected", "hola", false],
  ])("disables send when %s", (_label, input, isConnected) => {
    chat.state.isOpen = true;
    chat.state.input = input;
    chat.state.isConnected = isConnected;
    render(<GameChat gameId={1} alias="ana" stompClient={null} />);
    expect(screen.getByRole("button", { name: "➤" })).toBeDisabled();
  });

  it("enables send with text and a connection", () => {
    chat.state.isOpen = true;
    chat.state.input = "hola";
    render(<GameChat gameId={1} alias="ana" stompClient={null} />);
    expect(screen.getByRole("button", { name: "➤" })).toBeEnabled();
  });
});
