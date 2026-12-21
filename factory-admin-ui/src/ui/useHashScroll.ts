import { useEffect } from "react";
import { useLocation } from "react-router-dom";

/** Brings the element the address's hash names into view once the screen has drawn it, and again when `section` changes. */
export function useHashScroll(ready: boolean, section = "") {
  const { hash } = useLocation();
  useEffect(() => {
    if (ready && hash !== "") {
      document.getElementById(decodeURIComponent(hash.slice(1)))?.scrollIntoView({ block: "start" });
    }
  }, [ready, hash, section]);
}
