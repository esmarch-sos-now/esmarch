export type GuideId = 'face' | 'arms' | 'speech'

const line = {
  fill: 'none',
  stroke: 'currentColor',
  strokeWidth: 3,
  strokeLinecap: 'round' as const,
  strokeLinejoin: 'round' as const
}

// Head-and-shoulders bust shared by the "smile" and "speak" guides (viewBox 320 x 420).
function Bust({ speaking }: { speaking?: boolean }) {
  return (
    <g {...line}>
      {/* Head: rounded crown, gently tapered jaw */}
      <path d="M160 64c46 0 78 36 78 92 0 66-36 116-78 116s-78-50-78-116c0-56 32-92 78-92z" />
      {/* Ears */}
      <path d="M83 150c-12-4-19 6-17 20 2 15 10 25 20 24" />
      <path d="M237 150c12-4 19 6 17 20-2 15-10 25-20 24" />
      {/* Brows */}
      <path d="M114 136c10-7 22-8 32-4" />
      <path d="M206 136c-10-7-22-8-32-4" />
      {speaking ? (
        <>
          <ellipse cx="130" cy="162" rx="7" ry="5" />
          <ellipse cx="190" cy="162" rx="7" ry="5" />
          {/* Open mouth */}
          <ellipse cx="160" cy="226" rx="17" ry="13" />
        </>
      ) : (
        <>
          {/* Smiling eyes */}
          <path d="M118 162c7-8 17-8 24 0" />
          <path d="M178 162c7-8 17-8 24 0" />
          {/* Even smile: both corners at the same height */}
          <path d="M124 214c11 4 24 6 36 6s25-2 36-6" />
          <path d="M128 216c8 18 20 26 32 26s24-8 32-26" />
        </>
      )}
      {/* Nose */}
      <path d="M160 168v26c-4 4-9 5-13 3" />
      {/* Neck and shoulders */}
      <path d="M136 266c0 12-2 20-8 26-18 16-58 20-78 34-16 12-22 34-24 62" />
      <path d="M184 266c0 12 2 20 8 26 18 16 58 20 78 34 16 12 22 34 24 62" />
    </g>
  )
}

// Upper body with both arms out at shoulder height, hands slightly above the shoulder line.
function ArmsPose() {
  return (
    <g {...line}>
      <circle cx="160" cy="94" r="30" />
      {/* Neck, sloping shoulder, raised arm and hand, armpit, torso: one contour per side */}
      <path d="M149 122c0 9-2 15-8 18-12 6-30 9-48 11-10 1-18 1-26-1l-38-6c-12-2-21 4-21 13s8 14 20 14l40 3c12 1 20 4 26 9 6 6 8 14 8 24-1 50 1 104 6 158" />
      <path d="M171 122c0 9 2 15 8 18 12 6 30 9 48 11 10 1 18 1 26-1l38-6c12-2 21 4 21 13s-8 14-20 14l-40 3c-12 1-20 4-26 9-6 6-8 14-8 24 1 50-1 104-6 158" />
    </g>
  )
}

function SpeechWaves() {
  return (
    <g {...line} className="practice-waves">
      <path d="M256 208c8 10 8 26 0 36" />
      <path d="M274 194c14 18 14 46 0 64" />
      <path d="M292 180c20 26 20 66 0 92" />
    </g>
  )
}

export function PoseOutline({ id }: { id: GuideId }) {
  return (
    <svg className="practice-silhouette" viewBox="0 0 320 420" preserveAspectRatio="xMidYMid meet" aria-hidden="true">
      {id === 'arms' ? <ArmsPose /> : <Bust speaking={id === 'speech'} />}
      {id === 'speech' ? <SpeechWaves /> : null}
    </svg>
  )
}
