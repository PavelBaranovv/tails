const SESSION_KEY = "tails.shelter"

export type AccountRole = "SHELTER" | "ADMIN"

export type ShelterSession = {
  name: string
  email: string
  role: AccountRole
  token: string
}

type JwtClaims = {
  sub?: string
  role?: string
  shelterId?: number
}

export async function loginShelter(email: string, password: string) {
  let response: Response
  try {
    response = await fetch("/api/v1/auth/login", {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify({ email: email.trim(), password }),
    })
  } catch {
    throw new Error("Не удалось связаться с сервером.")
  }

  if (response.status === 401 || response.status === 400) {
    throw new Error("Неверный email или пароль")
  }
  if (response.status === 429) {
    throw new Error("Слишком много попыток входа. Попробуйте позже.")
  }
  if (!response.ok) {
    throw new Error("Не удалось войти. Попробуйте позже.")
  }

  const body = (await response.json()) as { token?: string }
  if (!body.token) {
    throw new Error("Не удалось войти. Попробуйте позже.")
  }

  const claims = decodeJwt(body.token)
  const role: AccountRole = claims.role === "ADMIN" ? "ADMIN" : "SHELTER"
  const session: ShelterSession = {
    name: claims.sub ?? email.trim(),
    email: claims.sub ?? email.trim(),
    role,
    token: body.token,
  }
  saveSession(session)

  if (role === "SHELTER") {
    const name = await shelterName(body.token)
    if (name) {
      saveSession({ ...session, name })
    }
  }

  return role
}

export function getShelterSession(): ShelterSession | null {
  const raw = localStorage.getItem(SESSION_KEY)
  if (!raw) {
    return null
  }
  try {
    const parsed = JSON.parse(raw) as Partial<ShelterSession>
    if (!parsed.name || !parsed.email || !parsed.token) {
      return null
    }
    return {
      name: parsed.name,
      email: parsed.email,
      role: parsed.role === "ADMIN" ? "ADMIN" : "SHELTER",
      token: parsed.token,
    }
  } catch {
    return null
  }
}

export function getShelterId() {
  const session = getShelterSession()
  if (!session) {
    return null
  }
  const shelterId = decodeJwt(session.token).shelterId
  return typeof shelterId === "number" ? shelterId : null
}

export function authHeaders(): Record<string, string> {
  const session = getShelterSession()
  return session ? { Authorization: `Bearer ${session.token}` } : {}
}

export function logoutShelter() {
  localStorage.removeItem(SESSION_KEY)
  window.dispatchEvent(new Event("tails-shelter-session"))
}

export function updateShelterSessionName(name: string) {
  const session = getShelterSession()
  if (!session) {
    return
  }
  saveSession({ ...session, name })
}

function saveSession(session: ShelterSession) {
  localStorage.setItem(SESSION_KEY, JSON.stringify(session))
  window.dispatchEvent(new Event("tails-shelter-session"))
}

async function shelterName(token: string) {
  try {
    const response = await fetch("/api/v1/shelter/profile", {
      headers: { Authorization: `Bearer ${token}` },
    })
    if (!response.ok) {
      return null
    }
    const profile = (await response.json()) as { name?: string }
    return profile.name ?? null
  } catch {
    return null
  }
}

function decodeJwt(token: string): JwtClaims {
  try {
    const payload = token.split(".")[1]
    if (!payload) {
      return {}
    }
    const json = atob(payload.replace(/-/g, "+").replace(/_/g, "/"))
    return JSON.parse(json) as JwtClaims
  } catch {
    return {}
  }
}
