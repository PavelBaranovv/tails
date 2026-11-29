import { useEffect, useState, type FormEvent } from "react"
import { Link, useLocation, useParams } from "react-router-dom"
import { createApplication } from "../api/applications"
import {
  ageInMonths,
  formatAge,
  getAnimal,
  sexLabel,
  speciesLabel,
  type AnimalCard,
} from "../api/animals"
import SiteHeader from "./SiteHeader.tsx"
import "./ApplicationPage.css"

function ApplicationPage() {
  const params = useParams()
  const location = useLocation()
  const [animal, setAnimal] = useState<AnimalCard | null>(null)
  const [missing, setMissing] = useState(false)
  const [name, setName] = useState("")
  const [phone, setPhone] = useState("")
  const [error, setError] = useState("")
  const [pending, setPending] = useState(false)
  const [created, setCreated] = useState<{ id: number } | null>(null)

  useEffect(() => {
    let cancelled = false
    setAnimal(null)
    setMissing(false)
    getAnimal(Number(params.id))
      .then((found) => {
        if (cancelled) {
          return
        }
        setAnimal(found)
        setMissing(found == null)
      })
      .catch(() => {
        if (!cancelled) {
          setMissing(true)
        }
      })
    return () => {
      cancelled = true
    }
  }, [params.id])

  if (!animal) {
    return (
      <div className="application-page">
        <SiteHeader />
        <main className="application">
          <p>{missing ? "Животное не найдено." : "Загрузка..."}</p>
          <Link to="/">Назад к каталогу</Link>
        </main>
      </div>
    )
  }

  async function submit(event: FormEvent) {
    event.preventDefault()
    const applicantName = name.trim()
    const applicantPhone = phone.trim().replace(/[\s()-]/g, "")
    if (applicantName.length < 2 || applicantName.length > 128) {
      setError("Имя должно быть от 2 до 128 символов.")
      return
    }
    if (!/^[+\d]{7,18}$/.test(applicantPhone)) {
      setError("Телефон: от 7 до 18 символов, только цифры и знак «+».")
      return
    }
    setError("")
    setPending(true)
    try {
      setCreated(
        await createApplication({
          animalId: animal!.id,
          applicantName,
          applicantPhone,
        }),
      )
    } catch (reason) {
      setError(reason instanceof Error ? reason.message : "Не удалось отправить заявку. Попробуйте позже.")
    } finally {
      setPending(false)
    }
  }

  if (created) {
    return (
      <div className="application-page">
        <SiteHeader />
        <main className="application">
          <section className="application__card">
            <h1>Заявка создана!</h1>
            <div className="application__success">
              <p>Заявка №{created.id} на усыновление отправлена в приют.</p>
              <p>{animal.name} уже готовится стать вашим хвостиком.</p>
            </div>
            <Link className="application__home" to="/">
              Вернуться на главную
            </Link>
          </section>
        </main>
      </div>
    )
  }

  const ageMonths = ageInMonths(animal)

  return (
    <div className="application-page">
      <SiteHeader />
      <main className="application">
        <Link className="application__back" to={`/animals/${animal.id}`} state={location.state}>
          ← Назад к профилю животного
        </Link>
        <section className="application__card">
          <h1>Заполните заявку</h1>
          <p className="application__lead">Мы передадим её в приют</p>
          <AnimalSummary animal={animal} ageMonths={ageMonths} />
          <form onSubmit={submit}>
            <label>
              <span>
                Имя <span className="application__required">*</span>
              </span>
              <input
                value={name}
                placeholder="Введите ваше имя"
                autoComplete="name"
                onChange={(event) => setName(event.target.value)}
              />
            </label>
            <label>
              <span>
                Телефон <span className="application__required">*</span>
              </span>
              <input
                value={phone}
                placeholder="+7 (___) ___-__-__"
                autoComplete="tel"
                inputMode="tel"
                onChange={(event) => setPhone(event.target.value)}
              />
            </label>
            {error && <p className="application__error">{error}</p>}
            <div className="application__actions">
              <button type="submit" disabled={pending}>
                Отправить заявку
              </button>
              <Link to={`/animals/${animal.id}`} state={location.state}>
                Отмена
              </Link>
            </div>
          </form>
        </section>
      </main>
    </div>
  )
}

function AnimalSummary({ animal, ageMonths }: { animal: AnimalCard; ageMonths: number | null }) {
  return (
    <div className="application__animal">
      {animal.photoUrl ? (
        <img src={animal.photoUrl} alt={animal.name} />
      ) : (
        <span className="application__photo" />
      )}
      <div>
        <h2>{animal.name}</h2>
        <ul>
          <li>{speciesLabel(animal.species, animal.sex)}</li>
          <li>{animal.sex == null ? "Пол неизвестен" : sexLabel(animal.sex)}</li>
          <li>{ageMonths == null ? "Возраст неизвестен" : formatAge(ageMonths)}</li>
          <li>{animal.breed == null ? "Порода неизвестна" : animal.breed}</li>
        </ul>
      </div>
    </div>
  )
}

export default ApplicationPage
