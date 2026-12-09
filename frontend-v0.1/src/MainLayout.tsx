import { useEffect, useMemo, useState } from 'react'
import { FILTERS, RECENT_SPOTS, REWARDS, STUDY_SPOTS } from './data/studySpots'
import SpotCard from './components/SpotCard'
import Header from './components/Header'
import HeroSection from './components/HeroSection'
import LocationBanner from './components/LocationBanner'
import SearchBar from './components/SearchBar'
import QuickActions from './components/QuickActions'
import RewardsPreview from './components/RewardsPreview'
import RewardDetails from './components/RewardDetails'
import SpotFilters from './components/SpotFilters'
import SpotSection from './components/SpotSection'
import MapView from './components/MapView'
import FlashBanner from './components/FlashBanner'
import SuggestSpotForm from './components/SuggestSpotForm'
import { distanceInMiles } from './utils/distance'

type UserLocation = {
  lat: number
  lng: number
}
// Tabs that can be opened directly with study-spots.jsp?nav=... (used by the Study Spot page header).
const NAV_TABS = ['Home', 'Find Spots', 'Rewards']

export default function MainLayout() {
  const currentUser = window.currentUser
  const isGuest = currentUser?.role?.toLowerCase() == 'guest'
  const [isLoggedIn, setIsLoggedIn] = useState(Boolean(currentUser && !isGuest))
  const [userLocation, setUserLocation] = useState<UserLocation | null>(null)
  const [showLocationBanner, setShowLocationBanner] = useState(true)
  const [locationError, setLocationError] = useState('')
  // const [locationDismissed, setLocationDismissed] = useState(false)
  const [search, setSearch] = useState('')
  // Students can suggest a new study spot for an admin to approve.
  const isStudent = currentUser?.role?.toLowerCase() === 'student'
  const [suggestOpen, setSuggestOpen] = useState(false)
  const [activeFilter, setActiveFilter] = useState('All')
  const [activeNav, setActiveNav] = useState(() => {
    const nav = new URLSearchParams(window.location.search).get('nav')
    return nav && NAV_TABS.includes(nav) ? nav : 'Home'
  })
  const requestUserLocation = () => {
    if (!navigator.geolocation) {
      setLocationError('Location is not supported by your browser.')
      return
    }

    navigator.geolocation.getCurrentPosition(
      (position) => {
        setUserLocation({
          lat: position.coords.latitude,
          lng: position.coords.longitude,
        })

        setLocationError('')
      },
      () => {
        setLocationError(
          'Please allow location access to use Near Me.'
        )
      }
    )
  }

  const handleFilterChange = (filter: string) => {
    setActiveFilter(filter)

    if (filter === 'Near Me' && !userLocation) {
      requestUserLocation()
    }
  }
  const filteredSpots = useMemo(() => {
    const query = search.toLowerCase().trim()

    const matches = STUDY_SPOTS.filter((spot) => {
      const accessType = spot.accessType.toLowerCase().replace(/[\s-]+/g, '_')

      const canAccess = !isGuest || accessType === 'public_access'
      const matchesSearch = !query || [spot.name, spot.location, ...spot.tags].some((value) => value.toLowerCase().includes(query))
      const matchesFilter =
        activeFilter === 'All'
        || (activeFilter === 'Quiet' && spot.noiseLevel === 'low')
        || (activeFilter === 'Open Now' && spot.open)
        || (activeFilter === 'Outlets' && spot.outlets === 'Available')
        // Crowdedness from the latest report: Available / Moderate / Crowded
        || (activeFilter === 'Not Crowded' && spot.crowded === 'Available')
        || (activeFilter === 'Has Printer' && spot.tags.includes('Printers'))
        || (activeFilter === 'Recently Updated' && spot.updated !== 'No reports')
        || activeFilter === 'Near Me' &&
        userLocation !== null &&
      spot.latitude.trim() !== '' &&
      spot.longitude.trim() !== '' &&
      // user is within a 0.3 mile radius of the study spot
      distanceInMiles(
          userLocation.lat,
          userLocation.lng,
          Number(spot.latitude),
          Number(spot.longitude)
      ) <= 0.3
      return canAccess && matchesSearch && matchesFilter
    })
    // Most recently updated: newest report first ("YYYY-MM-DD HH:mm" sorts as text); spots with no reports last.
    if (activeFilter === 'Recently Updated') {
      const time = (updated: string) => (/^\d{4}-/.test(updated) ? updated : '')
      return [...matches].sort((a, b) => time(b.updated).localeCompare(time(a.updated)))
    }
    return matches
  }, [search, activeFilter, isGuest, userLocation])

  const navigateTo = (nav: string) => {
    setActiveNav(nav)

    // Update the URL when changing pages.
    const url = new URL(window.location.href)
    url.searchParams.set('nav', nav)
    window.history.replaceState(null, '', url.toString())

    // Optional: scroll back to the top when changing pages
    window.scrollTo({
      top: 0,
      behavior: 'smooth',
    })
  }

  const suggestSpotBanner = (
    <div className="primary-background rounded-2xl p-5 sm:p-6 my-6 text-white shadow-sm">
      <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-4">
        <div>
          <h2 className="font-display text-2xl mb-2">
            📍 Know a great study spot?
          </h2>

          <p className="text-sm text-white/90">
            Help other Spartans discover new places to study.
          </p>

          <p className="text-sm text-yellow-200 font-medium mt-2">
            Earn 15 points when your spot is approved!
          </p>
        </div>

        <button
          type="button"
          onClick={() => setSuggestOpen(true)}
          className="bg-white text-primary px-6 py-3 rounded-xl text-sm font-semibold shadow-sm hover:shadow-lg transition-shadow"
        >
          + Suggest a Study Spot
        </button>
      </div>
    </div>
  )

  return (
    <div className="app-background min-h-screen">
      <Header
        isLoggedIn={isLoggedIn}
        activeNav={activeNav}
        onNavChange={navigateTo}
        onLoginToggle={() => {
          window.location.href = `${window.studyFinderContext ?? ''}/login.jsp`
        }}
      />

      <main className="px-6 pb-16">
        <FlashBanner key={activeNav} />
        {isStudent && suggestOpen && (
          <SuggestSpotForm onClose={() => setSuggestOpen(false)} />
        )}

        {/* =========================
            HOME PAGE
        ========================== */}
        {activeNav === 'Home' && (
          <>
            <HeroSection isLoggedIn={isLoggedIn} />

            {showLocationBanner && (
              <LocationBanner
                onDismiss={() => setShowLocationBanner(false)}
                onLocationChange={setUserLocation}
              />
            )}

            <SearchBar
              search={search}
              onSearchChange={setSearch}
              onSearch={() => navigateTo('Find Spots')}
            />

            <QuickActions onNavigate={navigateTo} />
            {isStudent && suggestSpotBanner}

            {isLoggedIn && (
              <RewardsPreview
                points={window.studentPoints ?? 0}
                //redeemedRewardIds={window.redeemedRewardIds ?? []}
                rewards={REWARDS}
                onViewRewards={() => navigateTo('Rewards')}
              />
            )}

            {isLoggedIn && (
              <SpotSection
                title="Recently Visited"
                spots={RECENT_SPOTS}
                compact
                onViewAll={() => navigateTo('Find Spots')}
              />
            )}

            <section>
              <div className="flex items-center justify-between mb-3">
                <h2 className="font-display text-xl text-main">
                  {isLoggedIn
                    ? 'Recommended for You'
                    : 'Popular Spots'}
                </h2>

                <button
                  onClick={() => navigateTo('Find Spots')}
                  className="btn-link text-xs"
                >
                  View all →
                </button>
              </div>

              <SpotFilters filters={FILTERS} activeFilter={activeFilter} onFilterChange={handleFilterChange} />

              <div className="grid grid-cols-1 gap-4">
                {filteredSpots.map((spot) => (
                  <SpotCard
                    key={spot.id}
                    spot={spot}
                  />
                ))}
              </div>
            </section>

            <div className="mt-10 text-center">
              <button
                onClick={() => navigateTo('Find Spots')}
                className="btn-primary inline-flex items-center gap-2 px-6 py-3 rounded-2xl text-sm shadow-md hover:shadow-lg"
              >
                🗺️ Explore All Study Spots
              </button>

              <p className="text-xs text-muted mt-2">
                {STUDY_SPOTS.length} spots available on campus
              </p>
            </div>
          </>
        )}


        {/* =========================
            FIND STUDY SPOTS PAGE
        ========================== */}
        {activeNav === 'Find Spots' && (
          <section className="pt-8">
            <div className="mb-6 flex flex-wrap items-end justify-between gap-3">
              <div>
                <h1 className="font-display text-3xl text-main mb-2">
                  Find Study Spots
                </h1>

                <p className="text-sm text-muted">
                  Search and filter study spaces around the SJSU campus.
                </p>
              </div>

            </div>
            {isStudent && suggestSpotBanner}

            {/* old version of suggest spot button, replaced with banner above
              isStudent && (
                <button type="button" onClick={() => setSuggestOpen(true)} className="btn-secondary px-4 py-2 text-sm">
                  Suggest a study spot
                </button>
              )}
            </div>
            {suggestOpen && <SuggestSpotForm onClose={() => setSuggestOpen(false)} />*/}


            {/* {!locationDismissed && (
              <LocationBanner
                onDismiss={() => setLocationDismissed(true)}
              />
            )} */}

            <SearchBar
              search={search}
              onSearchChange={setSearch}
              onSearch={() => { }}
            />

            <div className="mt-5">
              <SpotFilters filters={FILTERS} activeFilter={activeFilter} onFilterChange={handleFilterChange} />
            </div>

            <div className='mt-6'>
              <MapView spots={filteredSpots} userLocation={userLocation ?? undefined} activeFilter={activeFilter} />
            </div>

            <div className="mt-6 mb-3 flex items-center justify-between">
              <h2 className="font-display text-xl text-main">
                Available Study Spots
              </h2>

              <p className="text-xs text-muted">
                {filteredSpots.length} results
              </p>
            </div>

            <div className="grid grid-cols-1 gap-4">
              {filteredSpots.length > 0 ? (
                filteredSpots.map((spot) => (
                  <SpotCard
                    key={spot.id}
                    spot={spot}
                  />
                ))
              ) : (
                <div className="surface-background standard-border rounded-2xl p-8 text-center">
                  <p className="text-main font-medium">
                    No study spots found.
                  </p>

                  <p className="text-sm text-muted mt-1">
                    Try searching for another location.
                  </p>
                </div>
              )}
            </div>
          </section>
        )}


        {/* =========================
            REWARDS PAGE
        ========================== */}
        {activeNav === 'Rewards' && (
          <section className="pt-8">
            <div className="mb-6">
              <h1 className="font-display text-3xl text-main mb-2">
                Rewards
              </h1>

              <p className="text-sm text-muted">
                Earn points, unlock rewards, and make campus better together.
              </p>
            </div>

            {isLoggedIn ? (
              <>
                <div className="primary-background rounded-2xl p-6 sm:p-8 mb-8 text-white">
                  <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-5">
                    <div>
                      <p className="text-sm text-white/80 uppercase tracking-wide">
                        Your Available Points
                      </p>

                      <p className="font-display text-5xl mt-2">
                        {(window.studentPoints ?? 0).toLocaleString()}
                        <span className="text-xl ml-2">pts</span>
                      </p>

                      <p className="text-sm text-white/80 mt-3">
                        Keep contributing to unlock more exciting rewards!
                      </p>
                    </div>

                    <div className="sm:text-right">
                      <button
                        type="button"
                        onClick={() => navigateTo('Find Spots')}
                        className="bg-white text-primary px-5 py-3 rounded-xl text-sm font-semibold"
                      >
                        Find Study Spots →
                      </button>
                    </div>
                  </div>
                </div>

                <div className="surface-background standard-border rounded-2xl p-5 mb-8">
                  <h2 className="font-display text-lg text-main mb-3">
                    Make a Difference on Campus
                  </h2>

                  <div className="grid grid-cols-2 lg:grid-cols-4 gap-4 text-center">
                    <div>
                      <span className="text-3xl">📝</span>
                      <p className="text-sm text-main mt-2">Submit Reports</p>
                    </div>

                    <div>
                      <span className="text-3xl">✅</span>
                      <p className="text-sm text-main mt-2">Verify Reports</p>
                    </div>

                    <div>
                      <span className="text-3xl">📸</span>
                      <p className="text-sm text-main mt-2">Add Photos</p>
                    </div>

                    <div>
                      <span className="text-3xl">📍</span>
                      <p className="text-sm text-main mt-2">Suggest Study Spots</p>
                    </div>
                  </div>
                </div>

                <h2 className="font-display text-2xl text-main mb-4">
                  Explore Rewards
                </h2>

                <RewardDetails
                  points={window.studentPoints ?? 0}
                  rewards={REWARDS}
                //redeemedRewardIds={window.redeemedRewardIds ?? []}
                />
              </>
            ) : (
              <div className="surface-background standard-border rounded-2xl p-8 text-center">
                <h2 className="font-display text-xl text-main">
                  Log in to view your rewards
                </h2>

                <p className="text-sm text-muted mt-2">
                  Only registered SJSU students can earn and
                  redeem points.
                </p>
              </div>
            )}
          </section>
        )}

      </main>
    </div>
  )
}
