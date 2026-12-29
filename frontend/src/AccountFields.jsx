// The email and password boxes, shared by logging in, signing up and joining.
export default function AccountFields({ isNew, email, onEmail, password, onPassword }) {
  return (
    <>
      <label className="field">
        Email
        <input
          type="email"
          required
          maxLength={254}
          autoComplete="username"
          value={email}
          onChange={(event) => onEmail(event.target.value)}
        />
      </label>
      <label className="field">
        Password
        <input
          type="password"
          required
          minLength={isNew ? 12 : undefined}
          autoComplete={isNew ? 'new-password' : 'current-password'}
          aria-describedby={isNew ? 'password-hint' : undefined}
          value={password}
          onChange={(event) => onPassword(event.target.value)}
        />
      </label>
      {isNew && (
        <p id="password-hint" className="hint">
          Use at least 12 characters. A few random words work well.
        </p>
      )}
    </>
  );
}
