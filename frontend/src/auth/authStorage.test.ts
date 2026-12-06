import { describe, expect, it } from "vitest";
import { LS_TOKEN, LS_USER, loadToken, loadUser } from "./authStorage";

describe("authStorage", () => {
  it("uses the 'token' and 'user' localStorage keys", () => {
    expect(LS_TOKEN).toBe("token");
    expect(LS_USER).toBe("user");
  });

  it("loadToken returns null when no token is stored", () => {
    expect(loadToken()).toBeNull();
  });

  it("loadToken returns the stored token", () => {
    localStorage.setItem(LS_TOKEN, "abc");
    expect(loadToken()).toBe("abc");
  });

  it("loadUser returns null when no user is stored", () => {
    expect(loadUser()).toBeNull();
  });

  it("loadUser returns null for an empty stored value", () => {
    localStorage.setItem(LS_USER, "");
    expect(loadUser()).toBeNull();
  });

  it("loadUser parses the stored JSON user", () => {
    localStorage.setItem(LS_USER, JSON.stringify({ id: 1, alias: "ana" }));
    expect(loadUser<{ id: number; alias: string }>()).toEqual({ id: 1, alias: "ana" });
    expect(localStorage.getItem(LS_USER)).toBe('{"id":1,"alias":"ana"}');
  });

  it("loadUser removes a corrupt stored user and returns null", () => {
    localStorage.setItem(LS_USER, "{not json");
    localStorage.setItem(LS_TOKEN, "abc");

    expect(loadUser()).toBeNull();
    expect(localStorage.getItem(LS_USER)).toBeNull();
    expect(localStorage.getItem(LS_TOKEN)).toBe("abc");
  });
});
