import { useEffect, useState } from "react"
import { Link, useLocation, useParams } from "react-router-dom"
import { ageInMonths, formatAge, getAnimal, sexLabel, speciesLabel, type AnimalCard } from "../api/animals"
import SiteHeader from "./SiteHeader.tsx"
import "./AnimalPage.css"

function AnimalPage() {
  const params = useParams()
  const location = useLocation()
  const backTo =
    location.state?.backTo === "/shelter/applications" || location.state?.backTo === "/shelter/pets"
      ? location.state.backTo
      : "/"
  const backLabel =
    backTo === "/shelter/applications"
      ? "← Назад к заявкам"
      : backTo === "/shelter/pets"
        ? "← Назад к питомцам"
        : "← Назад к каталогу"
  const [animal, setAnimal] = useState<AnimalCard | null>(null)
  const [missing, setMissing] = useState(false)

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
      <div className="catalog-page">
        <SiteHeader />
        <main className="profile">
          <p>{missing ? "Животное не найдено." : "Загрузка..."}</p>
          <Link to={backTo}>{backLabel}</Link>
        </main>
      </div>
    )
  }

  const ageMonths = ageInMonths(animal)

  return (
    <div className="catalog-page">
      <SiteHeader />
      <main className="profile">
        <Link className="profile__back" to={backTo}>
          {backLabel}
        </Link>
        <div className="profile__top">
          <div className="profile__gallery">
            {animal.photoUrl ? (
              <img className="profile__photo" src={animal.photoUrl} alt={animal.name} />
            ) : (
              <div className="profile__photo" />
            )}
          </div>
          <section className="profile__card">
            <h1>{animal.name}</h1>
            <dl>
              <div>
                <dt>Вид животного</dt>
                <dd>{speciesLabel(animal.species, animal.sex)}</dd>
              </div>
              <div>
                <dt>Пол</dt>
                <dd>{animal.sex == null ? "Пол неизвестен" : sexLabel(animal.sex)}</dd>
              </div>
              <div>
                <dt>Возраст</dt>
                <dd>{ageMonths == null ? "Возраст неизвестен" : formatAge(ageMonths)}</dd>
              </div>
              <div>
                <dt>Порода</dt>
                <dd>{animal.breed == null ? "Порода неизвестна" : animal.breed}</dd>
              </div>
            </dl>
            {animal.description && (
              <div className="profile__description">
                <h2>Описание</h2>
                <p>{animal.description}</p>
              </div>
            )}
            <Link className="profile__adopt" to={`/animals/${animal.id}/apply`} state={location.state}>
              Приютить
            </Link>
          </section>
        </div>
        <section className="profile__shelter">
          <h2>О приюте</h2>
          <div className="profile__shelter-grid">
            <div>
              <span>Название приюта</span>
              <p>{animal.shelterName}</p>
            </div>
            <div>
              <span>Район</span>
              <p>{animal.district} район</p>
            </div>
            <div>
              <span>Контактные данные</span>
              <p>{animal.phone}</p>
            </div>
            <div>
              <span>Адрес</span>
              <p>
                {animal.address}
                <br />
                Санкт-Петербург
              </p>
            </div>
          </div>
        </section>
      </main>
    </div>
  )
}

export default AnimalPage
