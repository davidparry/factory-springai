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
    let timer = 0;
    const run = () => {
      getJson<T>(path).then(
        (value) => {
          if (live) {
            setData(value);
            setError("");
          }
        },
        (reason: unknown) => {
          if (live) {
            setError(reason instanceof Error ? reason.message : "request failed");
          }
        },
      ).finally(() => {
        if (live && refreshMs > 0) {
          timer = window.setTimeout(run, refreshMs);
        }
      });
    };
    run();
    return () => {
      live = false;
      window.clearTimeout(timer);
    };
  }, [path, bearer, tick, refreshMs]);
  return { data, error, reload: () => setTick((value) => value + 1) };
}

export const livePollMs = 3000;
