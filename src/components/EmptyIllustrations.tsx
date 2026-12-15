import React from 'react';

export const OpenBookWindowArt: React.FC<{ className?: string }> = ({ className = 'w-52 h-44' }) => (
  <svg viewBox="0 0 240 200" fill="none" className={className} aria-hidden="true">
    <defs>
      <radialGradient id="bookGlow" cx="50%" cy="62%" r="45%">
        <stop offset="0%" stopColor="var(--accent-gold)" stopOpacity="0.34" />
        <stop offset="100%" stopColor="var(--accent-gold)" stopOpacity="0" />
      </radialGradient>
    </defs>
    {/* Arched Library Window */}
    <path
      d="M70 160V72C70 40 92 20 120 20C148 20 170 40 170 72V160"
      stroke="var(--border-hairline)"
      strokeWidth="2"
      fill="var(--bg-surface)"
      fillOpacity="0.6"
    />
    <line x1="120" y1="20" x2="120" y2="160" stroke="var(--border-hairline)" strokeWidth="1.2" />
    <line x1="70" y1="88" x2="170" y2="88" stroke="var(--border-hairline)" strokeWidth="1.2" />
    <circle cx="120" cy="126" r="78" fill="url(#bookGlow)" />
    {/* Open Antique Book */}
    <path
      d="M46 154C68 144 96 146 120 160C144 146 172 144 194 154V112C172 102 144 104 120 118C96 104 68 102 46 112V154Z"
      fill="var(--bg-elevated)"
      stroke="var(--accent-gold)"
      strokeWidth="2"
      strokeLinejoin="round"
    />
    <line x1="120" y1="118" x2="120" y2="160" stroke="var(--accent-gold)" strokeWidth="1.5" />
    <path d="M62 122C78 117 95 119 109 127" stroke="var(--text-secondary)" strokeOpacity="0.5" strokeWidth="1.5" strokeLinecap="round" />
    <path d="M62 134C78 129 95 131 109 139" stroke="var(--text-secondary)" strokeOpacity="0.4" strokeWidth="1.5" strokeLinecap="round" />
    <path d="M178 122C162 117 145 119 131 127" stroke="var(--text-secondary)" strokeOpacity="0.5" strokeWidth="1.5" strokeLinecap="round" />
    <path d="M178 134C162 129 145 131 131 139" stroke="var(--text-secondary)" strokeOpacity="0.4" strokeWidth="1.5" strokeLinecap="round" />
  </svg>
);

export const EmptyShelfArmchairArt: React.FC<{ className?: string }> = ({ className = 'w-52 h-44' }) => (
  <svg viewBox="0 0 240 200" fill="none" className={className} aria-hidden="true">
    <rect x="46" y="24" width="110" height="144" rx="8" fill="var(--bg-surface)" stroke="var(--border-hairline)" strokeWidth="1.8" />
    <line x1="56" y1="62" x2="146" y2="62" stroke="var(--accent-gold)" strokeOpacity="0.45" strokeWidth="2" />
    <line x1="56" y1="100" x2="146" y2="100" stroke="var(--accent-gold)" strokeOpacity="0.45" strokeWidth="2" />
    <line x1="56" y1="138" x2="146" y2="138" stroke="var(--accent-gold)" strokeOpacity="0.45" strokeWidth="2" />
    {/* Floor Lamp */}
    <line x1="184" y1="54" x2="184" y2="168" stroke="var(--accent-gold)" strokeWidth="2" />
    <path d="M168 56L175 34H193L200 56H168Z" fill="var(--accent-gold)" fillOpacity="0.75" />
    {/* Armchair */}
    <path
      d="M94 118C94 108 102 102 112 102H138C148 102 156 108 156 118V154H94V118Z"
      fill="var(--bg-elevated)"
      stroke="var(--accent-gold)"
      strokeOpacity="0.7"
      strokeWidth="1.8"
    />
    <rect x="86" y="132" width="78" height="26" rx="8" fill="var(--bg-surface)" stroke="var(--border-hairline)" strokeWidth="1.6" />
  </svg>
);

export const QuillAndInkArt: React.FC<{ className?: string }> = ({ className = 'w-52 h-44' }) => (
  <svg viewBox="0 0 240 200" fill="none" className={className} aria-hidden="true">
    {/* Stacked Books */}
    <rect x="92" y="138" width="96" height="20" rx="4" fill="var(--bg-surface)" stroke="var(--accent-gold)" strokeOpacity="0.5" strokeWidth="1.6" />
    <rect x="102" y="116" width="80" height="18" rx="4" fill="var(--bg-elevated)" stroke="var(--border-hairline)" strokeWidth="1.5" />
    {/* Inkwell */}
    <rect x="64" y="128" width="26" height="30" rx="6" fill="var(--bg-elevated)" stroke="var(--accent-gold)" strokeWidth="1.6" />
    <rect x="69" y="118" width="16" height="10" rx="3" fill="var(--bg-surface)" stroke="var(--accent-gold)" strokeWidth="1.4" />
    {/* Feather Quill */}
    <path
      d="M78 122C94 74 128 36 168 26C156 58 134 90 92 118"
      fill="var(--accent-gold)"
      fillOpacity="0.24"
      stroke="var(--accent-gold)"
      strokeWidth="2"
      strokeLinecap="round"
      strokeLinejoin="round"
    />
    <line x1="77" y1="124" x2="150" y2="42" stroke="var(--accent-gold)" strokeWidth="1.6" strokeLinecap="round" />
  </svg>
);
