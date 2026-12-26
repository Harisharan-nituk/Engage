import { useLocation } from 'react-router-dom'

export function ComingSoonPage() {
  const location = useLocation()
  return (
    <div className="rounded-xl border border-dashed border-slate-300 bg-white p-8">
      <p className="text-xs uppercase tracking-wide text-slate-500">Module not implemented</p>
      <h2 className="mt-2 text-2xl font-semibold">{location.pathname}</h2>
      <p className="mt-3 max-w-2xl text-sm text-slate-600">
        This area is part of the product map, but its backend APIs and data model are not built yet. No sample metrics or placeholder records are shown.
      </p>
    </div>
  )
}
