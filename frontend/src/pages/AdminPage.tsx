import { useEffect, useState } from "react"
import { Navigate, NavLink, useParams } from "react-router-dom"
import {
  approveRegistration,
  listAdminShelters,
  listRegistrationRequests,
  rejectRegistration,
  type AdminRegistration,
  type AdminShelter,
} from "../api/admin"
import { getShelterSession } from "../api/auth"
import SiteHeader from "./SiteHeader.tsx"
import "./ShelterCabinetPage.css"
import "./AdminPage.css"

const sections = [
  { id: "shelters", label: "Приюты" },
  { id: "requests", label: "Заявки на регистрацию" },
] as const

function AdminPage() {
  const params = useParams()
  const current = sections.find((section) => section.id === params.section)
  const session = getShelterSession()
  const [shelters, setShelters] = useState<AdminShelter[]>([])
  const [requests, setRequests] = useState<AdminRegistration[]>([])
  const [loaded, setLoaded] = useState(false)
  const [loadError, setLoadError] = useState("")
  const [actionError, setActionError] = useState("")
  const [busyId, setBusyId] = useState<number | null>(null)
  const [version, setVersion] = useState(0)

  useEffect(() => {
    if (session?.role !== "ADMIN" || !current) {
      return
    }
    let cancelled = false
    setLoaded(false)
    setLoadError("")
    Promise.all([listAdminShelters(), listRegistrationRequests()])
      .then(([foundShelters, foundRequests]) => {
        if (cancelled) {
          return
        }
        setShelters(foundShelters)
        setRequests(foundRequests)
        setLoaded(true)
      })
      .catch((reason: unknown) => {
        if (cancelled) {
          return
        }
        setShelters([])
        setRequests([])
        setLoaded(true)
        setLoadError(reason instanceof Error ? reason.message : "Не удалось загрузить данные.")
      })
    return () => {
      cancelled = true
    }
  }, [current, session?.role, version])

  if (session?.role !== "ADMIN") {
    return <Navigate to="/login" replace />
  }

  if (!current) {
    return <Navigate to="/admin/shelters" replace />
  }

  async function decide(id: number, action: "approve" | "reject") {
    if (busyId != null) {
      return
    }
    setBusyId(id)
    setActionError("")
    try {
      if (action === "approve") {
        await approveRegistration(id)
      } else {
        await rejectRegistration(id)
      }
      setVersion((value) => value + 1)
    } catch (reason) {
      setActionError(reason instanceof Error ? reason.message : "Не удалось обработать заявку.")
    } finally {
      setBusyId(null)
    }
  }

  return (
    <div className="cabinet-page">
      <SiteHeader />
      <main className="cabinet">
        <nav className="cabinet__tabs">
          {sections.map((section) => (
            <NavLink
              key={section.id}
              to={`/admin/${section.id}`}
              className={({ isActive }) =>
                isActive ? "cabinet__tab cabinet__tab--active" : "cabinet__tab"
              }
            >
              {section.label}
            </NavLink>
          ))}
        </nav>
        {loadError && <p className="pets__empty">{loadError}</p>}
        {actionError && <p className="pets__empty">{actionError}</p>}
        {current.id === "shelters" ? (
          <section className="cabinet__panel">
            {!loaded ? (
              <p className="pets__empty">Загрузка...</p>
            ) : loadError ? null : shelters.length === 0 ? (
              <p className="pets__empty">Нет приютов</p>
            ) : (
              <ul className="admin__list">
                {shelters.map((shelter) => (
                  <li key={shelter.id} className="admin__shelter">
                    <span>{shelter.name}</span>
                    <span>{shelter.phone}</span>
                    <span>{shelter.email}</span>
                    <span>{shelter.district} район</span>
                    <span>{shelter.address}</span>
                    <span>{shelter.availableCount} доступно</span>
                  </li>
                ))}
              </ul>
            )}
          </section>
        ) : (
          <section className="cabinet__panel">
            {!loaded ? (
              <p className="pets__empty">Загрузка...</p>
            ) : loadError ? null : requests.length === 0 ? (
              <p className="pets__empty">Нет заявок</p>
            ) : (
              <ul className="admin__list">
                {requests.map((request) => (
                  <li key={request.id} className="admin__request">
                    <span>{request.name}</span>
                    <span>{request.address}</span>
                    <span>{request.district} район</span>
                    <span>{request.contactName}</span>
                    <span>{request.phone}</span>
                    <span>{request.email}</span>
                    <span className="admin__actions">
                      <button
                        type="button"
                        className="admin__approve"
                        disabled={busyId != null}
                        onClick={() => decide(request.id, "approve")}
                      >
                        Подтвердить
                      </button>
                      <button
                        type="button"
                        className="admin__reject"
                        disabled={busyId != null}
                        onClick={() => decide(request.id, "reject")}
                      >
                        Отказать
                      </button>
                    </span>
                  </li>
                ))}
              </ul>
            )}
          </section>
        )}
      </main>
    </div>
  )
}

export default AdminPage
