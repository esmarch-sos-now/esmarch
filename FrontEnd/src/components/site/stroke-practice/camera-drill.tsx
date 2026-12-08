'use client'

import { useEffect, useRef, useState } from 'react'
import { Check, CircleCheck, CircleHelp, CircleMinus, Hand, Mic, RotateCcw, Smile, TriangleAlert, type LucideIcon } from 'lucide-react'
import { cn } from '@/lib/utils'
import { strokePractice } from '@/content/stroke-practice'
import { PoseOutline, type GuideId } from './pose-frames'
import {
  FACE_MIN_SAMPLES,
  FACE_UNEVEN_RATIO,
  armSample,
  mouthCornerRatio,
  scoreArms,
  scoreDeltas,
  scoreSpeech,
  summarizeDrill,
  buildReport,
  type ArmSample,
  type DrillReport,
  type DrillSummary,
  type GestureVerdict,
  type SpeechVerdict
} from './score'

const WASM = 'https://cdn.jsdelivr.net/npm/@mediapipe/tasks-vision@1.2.2/wasm'
const FACE_MODEL = 'https://storage.googleapis.com/mediapipe-models/face_landmarker/face_landmarker/float16/1/face_landmarker.task'
const POSE_MODEL = 'https://storage.googleapis.com/mediapipe-models/pose_landmarker/pose_landmarker_lite/float16/1/pose_landmarker_lite.task'
const COUNTDOWN = [3, 2, 1] as const
const SAMPLE_MS = 4000

type Phase = 'idle' | 'preparing' | 'countdown' | 'face' | 'arms' | 'speech' | 'done' | 'error'
type SpeechStep = SpeechVerdict | 'skipped'

type DrillResult = {
  face: GestureVerdict
  arms: GestureVerdict
  speech: SpeechStep
  summary: DrillSummary
}

class DrillError extends Error {
  constructor(readonly kind: 'denied' | 'model') {
    super(kind)
  }
}

type BrowserSpeech = {
  lang: string
  continuous: boolean
  interimResults: boolean
  onresult: ((event: { results: ArrayLike<ArrayLike<{ transcript: string }>> }) => void) | null
  onerror: (() => void) | null
  start: () => void
  stop: () => void
}

function speechCtor(): (new () => BrowserSpeech) | null {
  const host = window as Window & {
    SpeechRecognition?: new () => BrowserSpeech
    webkitSpeechRecognition?: new () => BrowserSpeech
  }
  return host.SpeechRecognition ?? host.webkitSpeechRecognition ?? null
}

function sleep(ms: number) {
  return new Promise((resolve) => window.setTimeout(resolve, ms))
}

async function openCamera() {
  if (!navigator.mediaDevices?.getUserMedia) throw new DrillError('denied')
  try {
    return await navigator.mediaDevices.getUserMedia({
      audio: false,
      video: { facingMode: 'user', width: { ideal: 640 }, height: { ideal: 480 } }
    })
  } catch {
    throw new DrillError('denied')
  }
}

const MODEL_NOISE = /XNNPACK|TensorFlow Lite|inference_feedback_manager|OpenGL error checking|FaceBlendshapesGraph|NORM_RECT|gl_context/

function isModelNoise(args: unknown[]) {
  return MODEL_NOISE.test(args.map((item) => (typeof item === 'string' ? item : '')).join(' '))
}

function quietModelLogs() {
  const error = console.error
  const warn = console.warn
  console.error = (...args: unknown[]) => {
    if (!isModelNoise(args)) error(...args)
  }
  console.warn = (...args: unknown[]) => {
    if (!isModelNoise(args)) warn(...args)
  }
  return () => {
    console.error = error
    console.warn = warn
  }
}

async function loadModels() {
  try {
    const { FaceLandmarker, FilesetResolver, PoseLandmarker } = await import('@mediapipe/tasks-vision')
    const fileset = await FilesetResolver.forVisionTasks(WASM)
    const face = await FaceLandmarker.createFromOptions(fileset, {
      baseOptions: { modelAssetPath: FACE_MODEL, delegate: 'CPU' },
      runningMode: 'VIDEO',
      numFaces: 1
    })
    try {
      const pose = await PoseLandmarker.createFromOptions(fileset, {
        baseOptions: { modelAssetPath: POSE_MODEL, delegate: 'CPU' },
        runningMode: 'VIDEO',
        numPoses: 1
      })
      return { face, pose }
    } catch (error) {
      face.close()
      throw error
    }
  } catch (error) {
    if (error instanceof DrillError) throw error
    throw new DrillError('model')
  }
}

function failureCopy(error: unknown) {
  const { camera } = strokePractice
  if (error instanceof DrillError) return error.kind === 'denied' ? camera.denied : camera.modelError
  return camera.genericError
}

type StepState = 'idle' | 'upcoming' | 'active' | 'done'
type VerdictKind = 'good' | 'warn' | 'unknown'

const STEP_ICONS: Record<GuideId, LucideIcon> = { face: Smile, arms: Hand, speech: Mic }
const OUTCOME_ICONS: Record<VerdictKind, LucideIcon> = { good: Check, warn: TriangleAlert, unknown: CircleHelp }

function verdictKind(value: string): VerdictKind {
  if (value === 'even' || value === 'heard') return 'good'
  if (value === 'uneven') return 'warn'
  return 'unknown'
}

const BADGE_TONES: Record<VerdictKind, string> = {
  good: 'bg-[#e3f4ea] text-[#1f7a4d]',
  warn: 'bg-brand-soft text-brand-dark ring-1 ring-[#f3c3b8]',
  unknown: 'bg-[#fff1cc] text-[#7a4f00]'
}

function ResultRow({ id, label, kind, badge, detail, skipped }: { id: GuideId; label: string; kind: VerdictKind; badge: string; detail: string; skipped?: boolean }) {
  const Icon = STEP_ICONS[id]
  const BadgeIcon = kind === 'good' ? CircleCheck : kind === 'warn' ? TriangleAlert : skipped ? CircleMinus : CircleHelp
  return (
    <li className="flex items-start gap-3 rounded-2xl bg-paper px-3.5 py-3 ring-1 ring-[rgb(42_41_41/.06)]">
      <span aria-hidden="true" className="grid size-10 shrink-0 place-items-center rounded-xl bg-[#faf6f4] text-ink">
        <Icon className="size-5" strokeWidth={2.25} />
      </span>
      <div className="min-w-0 flex-1">
        <div className="flex flex-wrap items-center justify-between gap-x-3 gap-y-1">
          <strong className="text-[15px] font-extrabold text-ink">{label}</strong>
          <em className={cn('inline-flex items-center gap-1 rounded-full px-2.5 py-1 text-xs leading-none font-bold not-italic', BADGE_TONES[kind])}>
            <BadgeIcon aria-hidden="true" className="size-3.5" strokeWidth={2.5} />
            {badge}
          </em>
        </div>
        <p className="mt-1 text-sm leading-normal text-muted-foreground">{detail}</p>
      </div>
    </li>
  )
}

function ReportIcon({ tone }: { tone: DrillReport['tone'] }) {
  const Icon = tone === 'clear' ? CircleCheck : tone === 'attention' ? TriangleAlert : CircleHelp
  return (
    <span
      aria-hidden="true"
      className={cn(
        'grid size-11 shrink-0 place-items-center rounded-2xl',
        tone === 'clear' && 'bg-[#1f7a4d] text-white',
        tone === 'attention' && 'bg-brand text-white',
        tone === 'incomplete' && 'bg-brand-yellow text-ink',
      )}
    >
      <Icon className="size-5.5" strokeWidth={2.5} />
    </span>
  )
}

export default function CameraDrill({ onComplete }: { onComplete?: (result: DrillResult) => void }) {
  const { camera } = strokePractice
  const videoRef = useRef<HTMLVideoElement>(null)
  const runId = useRef(0)
  const recognitionRef = useRef<BrowserSpeech | null>(null)
  const [phase, setPhase] = useState<Phase>('idle')
  const [count, setCount] = useState(3)
  const [remain, setRemain] = useState(0)
  const [prompt, setPrompt] = useState(camera.facePrompt)
  const [guide, setGuide] = useState<GuideId | null>(null)
  const [preview, setPreview] = useState<GuideId>('face')
  const [status, setStatus] = useState('')
  const [result, setResult] = useState<DrillResult | null>(null)

  const stopStream = () => {
    const video = videoRef.current
    const stream = video?.srcObject
    if (stream instanceof MediaStream) stream.getTracks().forEach((track) => track.stop())
    if (video) video.srcObject = null
  }

  const stopRecognition = () => {
    try {
      recognitionRef.current?.stop()
    } catch {
      // The recognizer may already be stopped.
    }
    recognitionRef.current = null
  }

  useEffect(() => () => {
    runId.current += 1
    stopStream()
    stopRecognition()
  }, [])

  const alive = (id: number) => runId.current === id

  const countdown = async (id: number, step: GuideId, nextPrompt: string) => {
    setGuide(step)
    setPrompt(nextPrompt)
    setPhase('countdown')
    for (const value of COUNTDOWN) {
      if (!alive(id)) return false
      setCount(value)
      setStatus(`${nextPrompt} ${value}`)
      await sleep(1000)
    }
    return alive(id)
  }

  const sample = async (id: number, stepPrompt: string, onFrame: (timestamp: number) => void) => {
    const start = performance.now()
    let shown = -1
    let lastDetect = 0
    let stamp = Math.round(start)
    while (performance.now() - start < SAMPLE_MS) {
      if (!alive(id)) return false
      const left = Math.max(1, Math.ceil((SAMPLE_MS - (performance.now() - start)) / 1000))
      if (left !== shown) {
        shown = left
        setRemain(left)
        setStatus(`${stepPrompt} ${camera.remain(left)}`)
      }
      await new Promise<void>((resolve) => requestAnimationFrame(() => resolve()))
      const now = performance.now()
      if (now - lastDetect >= 100 && videoRef.current && videoRef.current.readyState >= 2) {
        lastDetect = now
        stamp = Math.max(stamp + 1, Math.round(now))
        try {
          onFrame(stamp)
        } catch {
          // Skip frames the model cannot read.
        }
      }
    }
    return alive(id)
  }

  const listen = (id: number, expected: string) => new Promise<SpeechVerdict>((resolve) => {
    const Ctor = speechCtor()
    if (!Ctor) {
      resolve('unclear')
      return
    }
    const rec = new Ctor()
    recognitionRef.current = rec
    rec.lang = 'vi-VN'
    rec.continuous = true
    rec.interimResults = true
    let text = ''
    let settled = false
    const finish = () => {
      if (settled) return
      settled = true
      try {
        rec.stop()
      } catch {
        // Already stopped when the phrase ended early.
      }
      recognitionRef.current = null
      resolve(alive(id) ? scoreSpeech(text, expected) : 'unclear')
    }
    rec.onresult = (event) => {
      text = Array.from(event.results).map((item) => item[0]?.transcript ?? '').join(' ')
    }
    rec.onerror = () => undefined
    try {
      rec.start()
    } catch {
      finish()
      return
    }
    window.setTimeout(finish, SAMPLE_MS)
  })

  const start = async () => {
    const id = runId.current + 1
    runId.current = id
    stopStream()
    stopRecognition()
    setResult(null)
    setGuide(null)
    setPhase('preparing')
    setStatus(camera.preparing)
    let models: Awaited<ReturnType<typeof loadModels>> | null = null
    const releaseLogs = quietModelLogs()
    try {
      const video = videoRef.current
      if (!video) throw new Error('missing video')
      // allSettled, not all: when one side fails the other may already hold the camera or the models, which are released
      // here instead of leaking (the camera light would stay on).
      const [opened, ready] = await Promise.allSettled([openCamera(), loadModels()])
      const release = () => {
        if (opened.status === 'fulfilled') opened.value.getTracks().forEach((track) => track.stop())
        if (ready.status === 'fulfilled') {
          ready.value.face.close()
          ready.value.pose.close()
        }
      }
      if (opened.status === 'rejected' || ready.status === 'rejected') {
        release()
        throw opened.status === 'rejected' ? opened.reason : (ready as PromiseRejectedResult).reason
      }
      if (!alive(id)) {
        release()
        return
      }
      const stream = opened.value
      const loaded = ready.value
      models = loaded
      video.srcObject = stream
      await video.play()

      const faceDeltas: number[] = []
      if (!(await countdown(id, 'face', camera.facePrompt))) return
      setPhase('face')
      const faceDone = await sample(id, camera.facePrompt, (timestamp) => {
        const landmarks = models?.face.detectForVideo(video, timestamp).faceLandmarks[0]
        if (!landmarks) return
        const ratio = mouthCornerRatio(landmarks)
        if (ratio !== null) faceDeltas.push(ratio)
      })
      if (!faceDone) return

      const armReadings: ArmSample[] = []
      if (!(await countdown(id, 'arms', camera.armsPrompt))) return
      setPhase('arms')
      const armsDone = await sample(id, camera.armsPrompt, (timestamp) => {
        const landmarks = models?.pose.detectForVideo(video, timestamp).landmarks[0]
        if (!landmarks) return
        const reading = armSample(landmarks)
        if (reading) armReadings.push(reading)
      })
      if (!armsDone) return

      let speech: SpeechStep = 'skipped'
      if (speechCtor()) {
        if (!(await countdown(id, 'speech', camera.speechPrompt))) return
        setPhase('speech')
        const spokenAt = performance.now()
        const ticker = window.setInterval(() => {
          if (!alive(id)) return
          const left = Math.max(1, Math.ceil((SAMPLE_MS - (performance.now() - spokenAt)) / 1000))
          setRemain(left)
          setStatus(`${camera.speechPrompt} ${camera.remain(left)}`)
        }, 250)
        try {
          speech = await listen(id, camera.phrase)
        } finally {
          window.clearInterval(ticker)
        }
        if (!alive(id)) return
      }

      const face = scoreDeltas(faceDeltas, FACE_MIN_SAMPLES, FACE_UNEVEN_RATIO)
      const arms = scoreArms(armReadings)
      const summary = summarizeDrill(face, arms)
      const outcome = { face, arms, speech, summary }
      if (!alive(id)) return
      setResult(outcome)
      setStatus(buildReport(face, arms).title)
      setPhase('done')
      onComplete?.(outcome)
    } catch (error) {
      if (!alive(id)) return
      setStatus(failureCopy(error))
      setPhase('error')
    } finally {
      releaseLogs()
      models?.face.close()
      models?.pose.close()
      if (alive(id)) stopStream()
    }
  }

  const live = phase === 'preparing' || phase === 'countdown' || phase === 'face' || phase === 'arms' || phase === 'speech'
  const posing = phase === 'countdown' || phase === 'face' || phase === 'arms' || phase === 'speech'
  const sampling = phase === 'face' || phase === 'arms' || phase === 'speech'
  const outline = posing && guide ? guide : preview
  const canPick = phase === 'idle' || phase === 'done' || phase === 'error'
  const frameIndex = camera.frames.findIndex((frame) => frame.id === outline)
  const activeIndex = posing && guide ? camera.frames.findIndex((frame) => frame.id === guide) : -1
  const report = result && phase === 'done' ? buildReport(result.face, result.arms) : null
  const StepIcon = STEP_ICONS[outline]

  const stepState = (index: number): StepState => {
    if (posing) return index < activeIndex ? 'done' : index === activeIndex ? 'active' : 'upcoming'
    if (phase === 'preparing') return 'upcoming'
    return 'idle'
  }

  const outcomeOf = (id: GuideId) => (result && phase === 'done' ? verdictKind(id === 'speech' ? result.speech : result[id]) : null)

  return (
    <section className="mt-10" aria-labelledby="practice-camera" aria-busy={live}>
      <h2 id="practice-camera" className="text-[clamp(22px,3vw,28px)] leading-tight font-extrabold text-ink">{camera.title}</h2>
      <p className="mt-2 max-w-160 text-base leading-[1.6] text-muted-foreground">{camera.intro}</p>

      <div className={cn('practice-stage', live && 'is-live', sampling && 'is-sampling')}>
        <video ref={videoRef} playsInline muted autoPlay hidden={!live} />
        <div className="practice-canvas">
          <div className="practice-brackets" aria-hidden="true"><i /><i /><i /><i /></div>
          <PoseOutline key={outline} id={outline} />
          <p className="practice-step">
            <StepIcon aria-hidden="true" />
            <span>{frameIndex + 1}/{camera.frames.length} · {camera.frames[frameIndex]?.title}</span>
          </p>
          {phase === 'countdown' ? (
            <div className="practice-count" aria-hidden="true">
              <svg viewBox="0 0 80 80">
                <circle className="practice-count-track" cx="40" cy="40" r="35" />
                <circle key={count} className="practice-count-arc" cx="40" cy="40" r="35" pathLength={100} />
              </svg>
              <span key={count}>{count}</span>
            </div>
          ) : null}
          {posing ? (
            <div className="practice-caption">
              <strong>{prompt}</strong>
              {sampling ? (
                <>
                  <span className="practice-progress" aria-hidden="true">
                    <i key={phase} style={{ animationDuration: `${SAMPLE_MS}ms` }} />
                  </span>
                  <span className="practice-remain">
                    {phase === 'speech' ? <><Mic aria-hidden="true" />{camera.listening} · </> : null}
                    {camera.remain(remain)}
                  </span>
                </>
              ) : null}
            </div>
          ) : null}
          {phase === 'preparing' ? (
            <p className="practice-wait">
              <i aria-hidden="true" />
              {status}
            </p>
          ) : null}
        </div>
        <div className="practice-deck">
          {canPick ? (
            <button type="button" className="practice-shutter" onClick={start} aria-label={phase === 'idle' ? camera.start : camera.again}>
              <i aria-hidden="true">{phase === 'idle' ? null : <RotateCcw />}</i>
              <em>{phase === 'idle' ? camera.shutter : camera.again}</em>
            </button>
          ) : null}
          <ol className="practice-steps" aria-label={camera.stepsLabel}>
            {camera.frames.map((frame, index) => {
              const state = stepState(index)
              const outcome = outcomeOf(frame.id)
              const selected = canPick && outline === frame.id
              const Icon = STEP_ICONS[frame.id]
              const Mark = outcome ? OUTCOME_ICONS[outcome] : state === 'done' ? Check : Icon
              return (
                <li key={frame.id} className={cn('practice-chip', `is-${state}`, outcome && `is-${outcome}`, selected && 'is-selected')}>
                  <button
                    type="button"
                    aria-pressed={outline === frame.id}
                    disabled={!canPick}
                    onClick={() => setPreview(frame.id)}
                  >
                    <span className="practice-chip-dot">
                      <Mark aria-hidden="true" />
                      <b aria-hidden="true">{frame.letter}</b>
                    </span>
                    <span className="practice-chip-label">{frame.title}</span>
                    {state === 'idle' ? (selected ? <span className="sr-only">, {camera.stepState.selected}</span> : null) : <span className="sr-only">, {camera.stepState[state]}</span>}
                  </button>
                </li>
              )
            })}
          </ol>
        </div>
      </div>

      <p className={phase === 'error' ? 'mx-auto mt-3 max-w-105 text-[15px] leading-normal font-semibold text-brand' : 'sr-only'} aria-live="polite">{phase === 'done' ? '' : status}</p>

      {report && result ? (
        <div className={cn(
          'mx-auto mt-5 max-w-160 rounded-3xl border p-5 shadow-[0_14px_36px_rgb(42_41_41/.07)]',
          report.tone === 'attention' && 'border-[#f3c3b8] bg-brand-soft',
          report.tone === 'incomplete' && 'border-[#ecdcae] bg-[#fffbf0]',
          report.tone === 'clear' && 'border-[#bfe3cf] bg-[#f3faf6]',
        )}>
          <div className="flex items-start gap-3.5">
            <ReportIcon tone={report.tone} />
            <div className="min-w-0">
              <p className="text-xs font-bold tracking-[.08em] text-brand uppercase">{camera.resultTitle}</p>
              <h3 className="mt-1 text-[21px] leading-snug font-extrabold text-ink" aria-live="polite">{report.title}</h3>
            </div>
          </div>
          <p className="mt-3 text-[15px] leading-normal text-ink">{report.body}</p>
          <ul className="mt-4 grid list-none gap-2 p-0">
            <ResultRow id="face" label={camera.steps.face} kind={verdictKind(result.face)} badge={camera.verdicts[result.face]} detail={camera.details.face[result.face]} />
            <ResultRow id="arms" label={camera.steps.arms} kind={verdictKind(result.arms)} badge={camera.verdicts[result.arms]} detail={camera.details.arms[result.arms]} />
            <ResultRow id="speech" label={camera.steps.speech} kind={verdictKind(result.speech)} badge={camera.speech[result.speech]} detail={camera.speechDetail[result.speech]} skipped={result.speech === 'skipped'} />
          </ul>
          <p className="mt-3.5 text-[13px] leading-normal font-semibold text-muted-foreground">{camera.note}</p>
        </div>
      ) : null}
    </section>
  )
}
