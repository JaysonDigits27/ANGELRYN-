import React from 'react';

interface CircularMessengerIconProps {
  size?: number;
  className?: string;
}

/**
 * Clean circular chat-bubble icon with a small upper-right chat tail/detail.
 * Matches the custom Canvas CircularMessengerIcon in Android MainActivity/LiteraryComponents.
 */
export const CircularMessengerIcon: React.FC<CircularMessengerIconProps> = ({
  size = 22,
  className,
}) => {
  return (
    <svg
      width={size}
      height={size}
      viewBox="0 0 24 24"
      fill="none"
      className={className}
      aria-hidden="true"
    >
      {/* Main circular chat bubble + upper-right chat tail */}
      <path
        d="M18.8 6.4L21.3 3.2L16.4 4.5C15.05 3.7 13.48 3.25 11.8 3.25C6.8 3.25 2.75 7.2 2.75 12.1C2.75 17.0 6.8 20.95 11.8 20.95C16.8 20.95 20.85 17.0 20.85 12.1C20.85 10.02 20.1 8.1 18.8 6.4Z"
        stroke="currentColor"
        strokeWidth="2"
        strokeLinecap="round"
        strokeLinejoin="round"
        fill="currentColor"
        fillOpacity="0.12"
      />
      {/* Subtle literary spark / three rhythm dots inside */}
      <circle cx="8.6" cy="12.1" r="1.1" fill="currentColor" />
      <circle cx="11.8" cy="12.1" r="1.1" fill="currentColor" />
      <circle cx="15.0" cy="12.1" r="1.1" fill="currentColor" />
    </svg>
  );
};
