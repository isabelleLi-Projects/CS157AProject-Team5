import { useState, type FormEvent, type ReactNode } from 'react'
import spartan from '../assets/logo/spartan.png'
type Mode = 'login' | 'signup' | 'verify'
type FieldName = 'fullName' | 'email' | 'password' | 'confirmPassword'
type FieldErrors = Partial<Record<FieldName, string>>

declare global {
  interface Window {
    authPage?: boolean
    authMode?: Mode
    authError?: string
    authSuccess?: string
    studyFinderContext?: string
  }
}

// Same rules the server enforces in AuthValidator.java.
const SJSU_EMAIL = /^[^\s@]+@sjsu\.edu$/i
const MIN_PASSWORD_LENGTH = 8
const FIELD_ORDER: FieldName[] = ['fullName', 'email', 'password', 'confirmPassword']

export default function LoginPage() {
  const [mode, setMode] = useState<Mode>(window.authMode ?? 'login')
  const [fullName, setFullName] = useState('')
  const [email, setEmail] = useState('')
  const [password, setPassword] = useState('')
  const [confirmPassword, setConfirmPassword] = useState('')
  const [showPassword, setShowPassword] = useState(false)
  const [fieldErrors, setFieldErrors] = useState<FieldErrors>({})
  const [formError, setFormError] = useState('')
  const [pending, setPending] = useState<'submit' | 'guest' | null>(null)
  const [authError, setAuthError] = useState(window.authError ?? '')

  const isSignup = mode === 'signup'
  const isVerify = mode === 'verify'
  const busy = pending !== null

  const switchMode = (next: Mode) => {
    setMode(next)
    setFieldErrors({})
    setFormError('')
    setPassword('')
    setConfirmPassword('')
  }

  const clearFieldError = (field: FieldName) => {
    if (fieldErrors[field]) {
      setFieldErrors((current) => ({ ...current, [field]: undefined }))
    }
  }

  const validate = (): FieldErrors => {
    const errors: FieldErrors = {}
    const trimmedEmail = email.trim()

    if (isSignup && !fullName.trim()) {
      errors.fullName = 'Enter your full name.'
    }

    if (!trimmedEmail) {
      errors.email = 'Enter your SJSU email.'
    } else if (!SJSU_EMAIL.test(trimmedEmail)) {
      errors.email = 'Use your SJSU email address, ending in @sjsu.edu.'
    }

    if (!password) {
      errors.password = isSignup ? 'Create a password.' : 'Enter your password.'
    } else if (isSignup && password.length < MIN_PASSWORD_LENGTH) {
      errors.password = `Use at least ${MIN_PASSWORD_LENGTH} characters.`
    }

    if (isSignup && password && confirmPassword !== password) {
      errors.confirmPassword = "Passwords don't match."
    }

    return errors
  }

  const focusFirstError = (errors: FieldErrors) => {
    const first = FIELD_ORDER.find((field) => errors[field])
    if (first) {
      document.getElementById(`auth-${first}`)?.focus()
    }
  }

  const handleSubmit = (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    setFormError('')

    const errors = validate()
    setFieldErrors(errors)
    if (Object.keys(errors).length > 0) {
      focusFirstError(errors)
      return
    }

    setPending('submit')
    event.currentTarget.submit()
  }

  const handleGuest = () => {
    const form = document.createElement('form')
    form.method = 'post'
    form.action = `${window.studyFinderContext ?? ''}/login.jsp`
    const modeInput = document.createElement('input')
    modeInput.type = 'hidden'
    modeInput.name = 'mode'
    modeInput.value = 'guest'
    form.appendChild(modeInput)
    document.body.appendChild(form)
    form.submit()
  }

  const passwordToggle = (
    <button
      type="button"
      onClick={() => setShowPassword((value) => !value)}
      aria-label={showPassword ? 'Hide password' : 'Show password'}
      aria-pressed={showPassword}
      className="auth-reveal absolute inset-y-0 right-0 px-3.5 text-xs font-semibold text-primary"
    >
      {showPassword ? 'Hide' : 'Show'}
    </button>
  )

  const serverError = window.authError ?? ''
  const serverSuccess = window.authSuccess ?? ''

  if (isVerify) {
    return (
      <AuthShell>
        <h1 className="font-display text-3xl text-main leading-tight">Verify your email</h1>
        <p className="text-sm text-muted mt-2 mb-7">Enter the six-digit code sent to your SJSU email address.</p>
        {serverSuccess && <p className="auth-success text-sm rounded-xl px-4 py-3 mb-4">{serverSuccess}</p>}
        {serverError && <p role="alert" className="auth-alert text-sm rounded-xl px-4 py-3 mb-4">{serverError}</p>}
        <form method="post" action={`${window.studyFinderContext ?? ''}/login.jsp`} className="space-y-4">
          <input type="hidden" name="mode" value="verify" />
          <div>
            <label htmlFor="auth-code" className="block text-sm font-medium text-main mb-1.5">Access code</label>
            <input id="auth-code" name="code" inputMode="numeric" pattern="[0-9]{6}" maxLength={6} required autoFocus placeholder="123456" className="auth-input" />
          </div>
          <button type="submit" className="btn-primary w-full py-3 text-sm mt-2">Verify email</button>
        </form>
        <p className="text-sm text-secondary mt-5"><a className="btn-link" href={`${window.studyFinderContext ?? ''}/login.jsp?view=signup`}>Start over</a></p>
      </AuthShell>
    )
  }

  return (
    <div className="app-background min-h-screen md:h-screen md:grid md:grid-cols-[minmax(0,5fr)_minmax(0,6fr)]">
      {/* Brand panel, shown from tablet width up */}
      <aside className="primary-background hidden md:flex flex-col justify-between p-10 lg:p-14">
        <Brand light />

        <div className="max-w-md">
          <p className="font-display text-5xl lg:text-6xl leading-[1.05] tracking-tight">
            Know before you walk over.
          </p>
          <p className="mt-5 text-base leading-relaxed text-white/80 max-w-sm">
            Students report noise, crowds, and outlets from where they&apos;re sitting, so you can
            pick a spot that fits how you study.
          </p>
        </div>
      </aside>

      <main className={`flex items-start justify-center px-6 md:overflow-y-auto ${isSignup ? 'py-6 md:py-6' : 'py-10 md:py-16'}`}>
        <div className="w-full max-w-sm md:my-auto">
          <div className={`md:hidden ${isSignup ? 'mb-6' : 'mb-10'}`}>
            <Brand />
          </div>

          <h1 className="font-display text-3xl text-main leading-tight">
            {isSignup ? 'Create your account' : 'Log in'}
          </h1>
          <p className={`text-sm text-muted ${isSignup ? 'mt-1 mb-4' : 'mt-2 mb-7'}`}>
            {isSignup
              ? "Only @sjsu.edu emails can sign up. Verify your email before your account is created."
              : 'Use your SJSU email to see every study spot and add reports.'}
          </p>

          <form method="post" action={`${window.studyFinderContext ?? ''}/login.jsp`} onSubmit={handleSubmit} noValidate className={isSignup ? 'space-y-3' : 'space-y-4'}>
            <input type="hidden" name="mode" value={isSignup ? 'signup' : 'login'} />
            {isSignup && (
              <TextField
                id="auth-fullName"
                label="Full name"
                value={fullName}
                onChange={(value) => {
                  setFullName(value)
                  setAuthError('')
                  clearFieldError('fullName')
                }}
                autoComplete="name"
                error={fieldErrors.fullName}
              />
            )}

            <TextField
              id="auth-email"
              label="SJSU email"
              type="email"
              value={email}
              onChange={(value) => {
                setEmail(value)
                setAuthError('')
                clearFieldError('email')
              }}
              autoComplete="email"
              placeholder="you@sjsu.edu"
              error={fieldErrors.email}
            />

            <TextField
              id="auth-password"
              label="Password"
              type={showPassword ? 'text' : 'password'}
              value={password}
              onChange={(value) => {
                setPassword(value)
                clearFieldError('password')
              }}
              autoComplete={isSignup ? 'new-password' : 'current-password'}
              hint={isSignup ? `At least ${MIN_PASSWORD_LENGTH} characters.` : undefined}
              hintOnFocusOnly={isSignup}
              error={fieldErrors.password}
              trailing={passwordToggle}
            />

            {isSignup && (
              <TextField
                id="auth-confirmPassword"
                label="Confirm password"
                type={showPassword ? 'text' : 'password'}
                value={confirmPassword}
                onChange={(value) => {
                  setConfirmPassword(value)
                  clearFieldError('confirmPassword')
                }}
                autoComplete="new-password"
                error={fieldErrors.confirmPassword}
              />
            )}

            {(formError || authError) && (
              <p role="alert" className="auth-alert text-sm rounded-xl px-4 py-3">
                {formError || authError}
              </p>
            )}

            <button
              type="submit"
              disabled={busy}
              className="btn-primary w-full py-3 text-sm mt-2"
            >
              {pending === 'submit'
                ? isSignup
                  ? 'Creating account…'
                  : 'Logging in…'
                : isSignup
                  ? 'Send verification code'
                  : 'Log in'}
            </button>
          </form>

          <p className={`text-sm text-secondary ${isSignup ? 'mt-4' : 'mt-5'}`}>
            {isSignup ? 'Already have an account? ' : 'New to StudyFinder? '}
            <button
              type="button"
              onClick={() => switchMode(isSignup ? 'login' : 'signup')}
              disabled={busy}
              className="btn-link"
            >
              {isSignup ? 'Log in' : 'Create an account'}
            </button>
          </p>

          <div className={`auth-divider ${isSignup ? 'my-4' : 'my-7'}`} role="separator">
            <span>or</span>
          </div>

          <button
            type="button"
            onClick={handleGuest}
            disabled={busy}
            className="btn-secondary w-full py-3 text-sm"
          >
            {pending === 'guest' ? 'Opening guest view…' : 'Continue as guest'}
          </button>
          {!isSignup && (
            <p className="text-xs text-muted mt-3 leading-relaxed">
              Guests can browse public spots like the Student Union and King Library. Log in to see
              every building and add your own reports.
            </p>
          )}
        </div>
      </main>
    </div>
  )
}
function FlashBanner({ message }: { message: string }) {
  if (!message) return null

  return (
    <div className="flash-error">
      {message}
    </div>
  )
}

function AuthShell({ children }: { children: ReactNode }) {
  return (
    <div className="app-background min-h-screen md:grid md:grid-cols-[minmax(0,5fr)_minmax(0,6fr)]">
      <aside className="primary-background hidden md:flex flex-col justify-between p-10 lg:p-14">
        <Brand light />
        <div className="max-w-md">
          <p className="font-display text-5xl lg:text-6xl leading-[1.05] tracking-tight">Know before you walk over.</p>
          <p className="mt-5 text-base leading-relaxed text-white/80 max-w-sm">Students report noise, crowds, and outlets from where they&apos;re sitting, so you can pick a spot that fits how you study.</p>
        </div>
      </aside>
      <main className="flex items-start md:items-center justify-center px-6 py-10 md:py-16">
        <div className="w-full max-w-sm">
          <div className="md:hidden mb-10"><Brand /></div>
          {children}
        </div>
      </main>
    </div>
  )
}

function Brand({ light = false }: { light?: boolean }) {
  return (
    <div className="flex items-center gap-2">
      <span className={light ? 'rounded-lg bg-white p-1' : ''}>
        <img src={spartan} alt="" className="logo-image" />
      </span>
      <span className={`font-display text-xl ${light ? 'text-white' : 'text-primary'}`}>
        SJSU Study Finder
      </span>
    </div>
  )
}

type TextFieldProps = {
  id: string
  label: string
  value: string
  onChange: (value: string) => void
  type?: string
  autoComplete?: string
  placeholder?: string
  hint?: string
  // Show the hint only while the field has focus (errors always show).
  hintOnFocusOnly?: boolean
  error?: string
  trailing?: ReactNode
}

function TextField({
  id,
  label,
  value,
  onChange,
  type = 'text',
  autoComplete,
  placeholder,
  hint,
  hintOnFocusOnly = false,
  error,
  trailing,
}: TextFieldProps) {
  const [focused, setFocused] = useState(false)
  const hintId = hint && !error && (!hintOnFocusOnly || focused) ? `${id}-hint` : undefined
  const errorId = error ? `${id}-error` : undefined

  return (
    <div>
      <label htmlFor={id} className="block text-sm font-medium text-main mb-1.5">
        {label}
      </label>
      <div className="relative">
        <input
          id={id}
          name={id.replace('auth-', '')}
          type={type}
          value={value}
          onChange={(event) => onChange(event.target.value)}
          onFocus={() => setFocused(true)}
          onBlur={() => setFocused(false)}
          autoComplete={autoComplete}
          placeholder={placeholder}
          aria-invalid={error ? true : undefined}
          aria-describedby={errorId ?? hintId}
          className={`auth-input ${trailing ? 'pr-16' : ''}`}
          
        />
        {trailing}
      </div>
      {hintId && (
        <p id={hintId} className="text-xs text-muted mt-1.5">
          {hint}
        </p>
      )}
      {errorId && (
        <p id={errorId} className="auth-field-error text-xs mt-1.5">
          {error}
        </p>
      )}
    </div>
  )
}
