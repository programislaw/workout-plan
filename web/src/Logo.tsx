/** Logo BąkFit: hantla w zaokrąglonym kafelku + napis. */
export default function Logo({ size = 56, showText = true }: { size?: number; showText?: boolean }) {
  return (
    <div className="logo" aria-label="BąkFit">
      <svg width={size} height={size} viewBox="0 0 64 64" role="img" aria-hidden>
        <defs>
          <linearGradient id="bf" x1="0" y1="0" x2="1" y2="1">
            <stop offset="0" stopColor="#ff7a18" />
            <stop offset="1" stopColor="#e5484d" />
          </linearGradient>
        </defs>
        <rect width="64" height="64" rx="16" fill="url(#bf)" />
        <g fill="#fff">
          <rect x="9" y="24" width="7" height="16" rx="2" />
          <rect x="16" y="19" width="8" height="26" rx="2.5" />
          <rect x="24" y="29" width="16" height="6" rx="1" />
          <rect x="40" y="19" width="8" height="26" rx="2.5" />
          <rect x="48" y="24" width="7" height="16" rx="2" />
        </g>
      </svg>
      {showText && (
        <span className="logo-text" style={{ fontSize: size * 0.6 }}>
          Bąk<b>Fit</b>
        </span>
      )}
    </div>
  )
}
