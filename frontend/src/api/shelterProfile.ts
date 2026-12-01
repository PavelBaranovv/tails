import { authHeaders } from "./auth"

export type ShelterProfile = {
  name: string
  district: string
  address: string
  phone: string
}

export function getShelterProfile() {
  return requestProfile("GET")
}

export function updateShelterProfile(next: ShelterProfile) {
  return requestProfile("PUT", next)
}

async function requestProfile(method: "GET" | "PUT", body?: ShelterProfile): Promise<ShelterProfile> {
  let response: Response
  try {
    response = await fetch("/api/v1/shelter/profile", {
      method,
      headers: {
        ...authHeaders(),
        ...(body ? { "Content-Type": "application/json" } : {}),
      },
      body: body ? JSON.stringify(body) : undefined,
    })
  } catch {
    throw new Error("Не удалось связаться с сервером.")
  }

  if (response.status === 401 || response.status === 403) {
    throw new Error("Сессия истекла. Войдите снова.")
  }
  if (response.status === 400) {
    throw new Error("Проверьте данные профиля.")
  }
  if (!response.ok) {
    throw new Error(method === "GET" ? "Не удалось загрузить профиль." : "Не удалось сохранить профиль.")
  }

  const profile = (await response.json()) as Partial<ShelterProfile>
  if (!profile.name || !profile.district || !profile.address || !profile.phone) {
    throw new Error(method === "GET" ? "Не удалось загрузить профиль." : "Не удалось сохранить профиль.")
  }
  return {
    name: profile.name,
    district: profile.district,
    address: profile.address,
    phone: profile.phone,
  }
}
