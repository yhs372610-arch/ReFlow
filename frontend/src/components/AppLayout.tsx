import { useState } from 'react'
import type { ReactNode } from 'react'
import { NavLink } from 'react-router'

interface AppLayoutProps {
  children: ReactNode
}

const MENUS = [
  { path: '/', label: '운영 대시보드' },
  { path: '/regions', label: '지역별 자료' },
  { path: '/simulation', label: '반입안 비교' },
  { path: '/history', label: '저장한 반입안' },
]

// 왼쪽 메뉴와 본문. 좁은 화면에서는 메뉴 버튼을 눌러 펼친다.
// 아직 만들지 않은 화면은 메뉴에 넣지 않는다.
export default function AppLayout({ children }: AppLayoutProps) {
  const [menuOpen, setMenuOpen] = useState(false)

  return (
    <div className="min-h-screen lg:flex">
      <aside className="bg-sidebar text-white lg:w-60 lg:shrink-0">
        <div className="flex items-center justify-between px-5 py-4">
          <span className="text-xl font-bold">ReFlow</span>
          <button
            type="button"
            aria-expanded={menuOpen}
            aria-controls="main-menu"
            onClick={() => setMenuOpen(!menuOpen)}
            className="cursor-pointer rounded-md border border-white/60 px-3 py-1.5 text-sm focus-visible:outline-white lg:hidden"
          >
            {menuOpen ? '메뉴 닫기' : '메뉴'}
          </button>
        </div>
        <nav
          id="main-menu"
          aria-label="주 메뉴"
          className={`px-3 pb-4 lg:block ${menuOpen ? 'block' : 'hidden'}`}
        >
          {MENUS.map((menu) => (
            <NavLink
              key={menu.path}
              to={menu.path}
              onClick={() => setMenuOpen(false)}
              className={({ isActive }) =>
                `mb-1 block rounded-md px-3 py-2 focus-visible:outline-white ${
                  isActive ? 'bg-white/15 font-semibold' : 'hover:bg-white/10'
                }`
              }
            >
              {menu.label}
            </NavLink>
          ))}
        </nav>
      </aside>
      {/* min-w-0이 없으면 차트와 표가 본문을 밀어내 페이지가 가로로 넘친다. */}
      <main className="min-w-0 flex-1 p-4 lg:p-8">
        <div className="mx-auto max-w-7xl">{children}</div>
      </main>
    </div>
  )
}
