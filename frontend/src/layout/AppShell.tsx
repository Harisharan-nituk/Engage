import { useState } from 'react'
import { NavLink, Outlet, useNavigate } from 'react-router-dom'
import { useQuery } from '@tanstack/react-query'
import { api } from '../api/client'
import type { ApiResponse, Workspace } from '../api/types'
import { useAuth } from '../auth/AuthContext'
import { NAV_GROUPS } from './nav'

export function AppShell() {
  const { session, logout, applySession } = useAuth()
  const navigate = useNavigate()
  const [menuOpen, setMenuOpen] = useState(false)
  const workspaces = useQuery({
    queryKey: ['workspaces'],
    queryFn: async () => {
      const response = await api.get<ApiResponse<Workspace[]>>('/api/v1/workspaces')
      return response.data.data
    },
  })

  async function switchWorkspace(workspaceId: string) {
    const response = await api.post<ApiResponse<typeof session>>(`/api/v1/workspaces/${workspaceId}/switch`)
    if (response.data.data) {
      applySession(response.data.data)
    }
  }

  return (
    <div className="flex min-h-screen bg-[#f3f5f8] text-slate-900">
      <aside className="hidden w-72 flex-col border-r border-slate-200 bg-[#102033] text-slate-100 md:flex">
        <div className="border-b border-white/10 px-5 py-5">
          <p className="text-xs uppercase tracking-[0.2em] text-teal-300">Engage</p>
          <h1 className="mt-1 text-lg font-semibold">Customer engagement</h1>
          <p className="mt-2 text-sm text-slate-300">{session?.organization.name}</p>
        </div>
        <ShellNav onNavigate={() => setMenuOpen(false)} />
      </aside>
      {menuOpen && (
        <div className="fixed inset-0 z-40 md:hidden">
          <button className="absolute inset-y-0 right-0 left-72 bg-slate-900/50" aria-label="Close menu" onClick={() => setMenuOpen(false)} />
          <aside className="relative flex h-full w-72 flex-col bg-[#102033] text-slate-100">
            <div className="border-b border-white/10 px-5 py-5">
              <p className="text-xs uppercase tracking-[0.2em] text-teal-300">Engage</p>
              <h1 className="mt-1 text-lg font-semibold">Customer engagement</h1>
              <p className="mt-2 text-sm text-slate-300">{session?.organization.name}</p>
            </div>
            <ShellNav onNavigate={() => setMenuOpen(false)} />
          </aside>
        </div>
      )}
      <div className="flex min-w-0 flex-1 flex-col">
        <header className="flex flex-wrap items-center justify-between gap-3 border-b border-slate-200 bg-white px-4 py-3 md:px-6">
          <div className="flex items-center gap-3">
            <button
              className="rounded-md border border-slate-300 px-3 py-1.5 text-sm md:hidden"
              onClick={() => setMenuOpen(true)}
            >
              Menu
            </button>
            <span className="rounded-full bg-amber-100 px-2.5 py-1 text-xs font-medium text-amber-800">
              {session?.workspace.environment}
            </span>
            <select
              className="rounded-md border border-slate-300 bg-white px-2 py-1 text-sm"
              value={session?.workspace.id}
              onChange={(event) => switchWorkspace(event.target.value)}
            >
              {(workspaces.data ?? []).map((workspace) => (
                <option key={workspace.id} value={workspace.id}>
                  {workspace.name}
                </option>
              ))}
            </select>
          </div>
          <div className="flex items-center gap-4 text-sm">
            <div className="hidden text-right sm:block">
              <p className="font-medium">{session?.user.firstName} {session?.user.lastName}</p>
              <p className="text-xs text-slate-500">{session?.role.replaceAll('_', ' ')}</p>
            </div>
            <button
              className="rounded-md border border-slate-300 px-3 py-1.5 hover:bg-slate-50"
              onClick={async () => {
                await logout()
                navigate('/login')
              }}
            >
              Log out
            </button>
          </div>
        </header>
        <main className="flex-1 overflow-y-auto p-4 md:p-6">
          <Outlet />
        </main>
      </div>
    </div>
  )
}

function ShellNav({ onNavigate }: { onNavigate: () => void }) {
  return (
    <nav className="flex-1 overflow-y-auto px-3 py-4">
      {NAV_GROUPS.map((group) => (
        <div key={group.title} className="mb-5">
          <p className="px-2 text-[11px] font-semibold uppercase tracking-wider text-slate-400">{group.title}</p>
          <div className="mt-2 space-y-1">
            {group.items.map((item) => (
              <NavLink
                key={item.path}
                to={item.path}
                end={item.path === '/'}
                onClick={onNavigate}
                className={({ isActive }) =>
                  `flex items-center justify-between rounded-md px-2 py-1.5 text-sm ${
                    isActive ? 'bg-teal-500/20 text-white' : 'text-slate-300 hover:bg-white/5'
                  }`
                }
              >
                <span>{item.label}</span>
                {!item.ready && <span className="text-[10px] uppercase text-slate-500">Soon</span>}
              </NavLink>
            ))}
          </div>
        </div>
      ))}
    </nav>
  )
}
