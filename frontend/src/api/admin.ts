import { authHeaders } from "./auth"

export type AdminShelter = {
  id: number
  name: string
  phone: string
  email: string
  district: string
  address: string
  availableCount: number | null
}

export type AdminRegistration = {
  id: number
  name: string
  district: string
  address: string
  contactName: string
  phone: string
  email: string
}

type ShelterJson = {
  id?: number
  name?: string
  phone?: string
  email?: string
  district?: string
  address?: string
  availableAnimalsCount?: number | null
}

type RegistrationJson = {
  id?: number
  shelterName?: string
  district?: string
  address?: string
  contactName?: string
  phone?: string
  email?: string
}

export async function listAdminShelters() {
  const response = await request("/api/v1/admin/shelters")
  if (!response.ok) {
    throw await apiError(response, "Не удалось загрузить приюты.")
  }
  const body = (await response.json()) as { content?: ShelterJson[] }
  return (body.content ?? []).map(toShelter)
}

export async function listRegistrationRequests() {
  const response = await request("/api/v1/admin/registration-requests")
  if (!response.ok) {
    throw await apiError(response, "Не удалось загрузить заявки.")
  }
  const body = (await response.json()) as { content?: RegistrationJson[] }
  return (body.content ?? []).map(toRegistration)
}

export async function approveRegistration(id: number) {
  const response = await request(`/api/v1/admin/registration-requests/${id}/approve`, "POST")
  if (!response.ok) {
    throw await apiError(response, "Не удалось подтвердить заявку.")
  }
}

export async function rejectRegistration(id: number) {
  const response = await request(`/api/v1/admin/registration-requests/${id}/reject`, "POST")
  if (!response.ok) {
    throw await apiError(response, "Не удалось отказать в заявке.")
  }
}

function toShelter(item: ShelterJson): AdminShelter {
  return {
    id: item.id ?? 0,
    name: item.name ?? "",
    phone: item.phone ?? "",
    email: item.email ?? "",
    district: item.district ?? "",
    address: item.address ?? "",
    availableCount: item.availableAnimalsCount ?? null,
  }
}

function toRegistration(item: RegistrationJson): AdminRegistration {
  return {
    id: item.id ?? 0,
    name: item.shelterName ?? "",
    district: item.district ?? "",
    address: item.address ?? "",
    contactName: item.contactName ?? "",
    phone: item.phone ?? "",
    email: item.email ?? "",
  }
}

async function request(url: string, method = "GET") {
  try {
    return await fetch(url, { method, headers: authHeaders() })
  } catch {
    throw new Error("Не удалось связаться с сервером.")
  }
}

async function apiError(response: Response, fallback: string) {
  if (response.status === 401 || response.status === 403) {
    return new Error("Сессия истекла. Войдите снова.")
  }
  if (response.status === 404) {
    return new Error("Заявка не найдена.")
  }
  if (response.status === 409) {
    return new Error("Заявка уже обработана.")
  }
  return new Error(fallback)
}
