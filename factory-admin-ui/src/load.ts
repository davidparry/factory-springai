import { createContext, useContext, useEffect, useState } from "react";
import { getJson } from "./api";

export const TokenContext = createContext("");

export function useLoad<T>(path: string, refreshMs = 0): { data: T | null; error: string; reload: () => void } {
  const [data, setData] = useState<T | null>(null);
  const [error, setError] = useState("");
  const [tick, setTick] = useState(0);
  const bearer = useContext(TokenContext);
  useEffect(() => {
    let live = true;
    setError("");
    getJson<T>(path).then(
      (value) => {
        if (live) {
          setData(value);
          setError("");
        }
      },
      (reason: unknown) => {
        if (live) {
          setData(null);
          setError(reason instanceof Error ? reason.message : "request failed");
        }
      },
    );
    return () => {
      live = false;
    };
  }, [path, bearer, tick]);
  useEffect(() => {
    if (refreshMs <= 0) {
      return;
    }
    const id = window.setInterval(() => setTick((value) => value + 1), refreshMs);
    return () => window.clearInterval(id);
  }, [refreshMs]);
  return { data, error, reload: () => setTick((value) => value + 1) };
}

export const livePollMs = 3000;
