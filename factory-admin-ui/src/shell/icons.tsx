import type { ReactNode } from "react";
import type { IconName } from "./nav";

const paths: Record<IconName | "menu" | "eye" | "eyeOff" | "close", ReactNode> = {
  overview: (
    <>
      <rect x="3.5" y="3.5" width="7" height="8" rx="1.5" />
      <rect x="13.5" y="3.5" width="7" height="5" rx="1.5" />
      <rect x="13.5" y="11.5" width="7" height="9" rx="1.5" />
      <rect x="3.5" y="14.5" width="7" height="6" rx="1.5" />
    </>
  ),
  events: (
    <>
      <path d="M9 6.5h11M9 12h11M9 17.5h11" />
      <circle cx="4.75" cy="6.5" r="1.1" />
      <circle cx="4.75" cy="12" r="1.1" />
      <circle cx="4.75" cy="17.5" r="1.1" />
    </>
  ),
  prometheus: (
    <>
      <path d="M3.5 3.5v17h17" />
      <path d="m7.5 15 3.5-4 3 2.5 5-6" />
    </>
  ),
  requirements: <path d="M20.5 14.5a2 2 0 0 1-2 2h-10l-5 4v-15a2 2 0 0 1 2-2h13a2 2 0 0 1 2 2z" />,
  workflow: (
    <>
      <rect x="3.5" y="3.5" width="6" height="6" rx="1.5" />
      <rect x="14.5" y="14.5" width="6" height="6" rx="1.5" />
      <path d="M6.5 9.5v2.5a2.5 2.5 0 0 0 2.5 2.5h5.5" />
    </>
  ),
  runs: (
    <>
      <circle cx="12" cy="12" r="8.5" />
      <path d="m10 8.75 5 3.25-5 3.25z" />
    </>
  ),
  links: (
    <>
      <path d="M10 13.5a4.5 4.5 0 0 0 6.36.4l2.6-2.6a4.5 4.5 0 0 0-6.36-6.36l-1.3 1.3" />
      <path d="M14 10.5a4.5 4.5 0 0 0-6.36-.4l-2.6 2.6a4.5 4.5 0 0 0 6.36 6.36l1.3-1.3" />
    </>
  ),
  agents: (
    <>
      <rect x="4" y="8" width="16" height="11.5" rx="2.5" />
      <path d="M12 8V4.5" />
      <circle cx="12" cy="3.75" r="0.9" />
      <path d="M9 13v1.5M15 13v1.5" />
    </>
  ),
  servers: (
    <>
      <rect x="3.5" y="4" width="17" height="7" rx="1.5" />
      <rect x="3.5" y="13" width="17" height="7" rx="1.5" />
      <path d="M7.5 7.5h.01M7.5 16.5h.01" />
    </>
  ),
  improvements: (
    <>
      <path d="M9.5 18h5M10.5 21h3" />
      <path d="M12 3a6 6 0 0 0-3.6 10.8c.6.5 1 1.2 1.1 2v.2h5v-.2c.1-.8.5-1.5 1.1-2A6 6 0 0 0 12 3z" />
    </>
  ),
  menu: <path d="M4 6.5h16M4 12h16M4 17.5h16" />,
  close: <path d="M6 6l12 12M18 6 6 18" />,
  eye: (
    <>
      <path d="M2.5 12s3.5-6.5 9.5-6.5 9.5 6.5 9.5 6.5-3.5 6.5-9.5 6.5S2.5 12 2.5 12z" />
      <circle cx="12" cy="12" r="2.75" />
    </>
  ),
  eyeOff: (
    <>
      <path d="M10.6 5.6A9.9 9.9 0 0 1 12 5.5c6 0 9.5 6.5 9.5 6.5a17 17 0 0 1-2.7 3.4M6.6 6.6C4 8.3 2.5 12 2.5 12s3.5 6.5 9.5 6.5a9.6 9.6 0 0 0 5.4-1.6" />
      <path d="M9.9 9.9a3 3 0 0 0 4.2 4.2M3.5 3.5l17 17" />
    </>
  ),
};

export function Icon({ name }: { name: keyof typeof paths }) {
  return (
    <svg
      className="icon"
      viewBox="0 0 24 24"
      fill="none"
      stroke="currentColor"
      strokeWidth="1.75"
      strokeLinecap="round"
      strokeLinejoin="round"
      aria-hidden="true"
      focusable="false"
    >
      {paths[name]}
    </svg>
  );
}
