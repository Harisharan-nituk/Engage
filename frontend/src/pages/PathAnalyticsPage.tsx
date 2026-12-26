import { useMemo, useState, type FormEvent } from 'react'
import { useQuery } from '@tanstack/react-query'
import { api, apiErrorMessage } from '../api/client'
import type { ApiResponse, CustomerAnalytics, PathAnalytics, Segment } from '../api/types'

export function PathAnalyticsPage() {
  const [eventName, setEventName] = useState('Product Viewed')
  const [direction, setDirection] = useState('FORWARD')
  const [steps, setSteps] = useState('5')
  const [windowHours, setWindowHours] = useState('168')
  const [collapseRepeats, setCollapseRepeats] = useState(true)
  const [excludeEvents, setExcludeEvents] = useState('')
  const [segmentId, setSegmentId] = useState('')
  const [submitted, setSubmitted] = useState({
    eventName: 'Product Viewed',
    direction: 'FORWARD',
    steps: '5',
    windowHours: '168',
    collapseRepeats: true,
    excludeEvents: '',
    segmentId: '',
  })

  const events = useQuery({
    queryKey: ['analytics-customers'],
    queryFn: async () => (await api.get<ApiResponse<CustomerAnalytics>>('/api/v1/analytics/customers')).data.data,
  })
  const segments = useQuery({
    queryKey: ['segments'],
    queryFn: async () => (await api.get<ApiResponse<Segment[]>>('/api/v1/segments')).data.data,
  })
  const paths = useQuery({
    queryKey: ['analytics-paths', submitted],
    enabled: Boolean(submitted.eventName),
    queryFn: async () => (await api.get<ApiResponse<PathAnalytics>>('/api/v1/analytics/paths', {
      params: {
        event: submitted.eventName,
        direction: submitted.direction,
        steps: submitted.steps,
        windowHours: submitted.windowHours,
        collapseRepeats: submitted.collapseRepeats,
        excludeEvents: submitted.excludeEvents || undefined,
        segmentId: submitted.segmentId || undefined,
      },
    })).data.data,
  })

  function onSubmit(formEvent: FormEvent) {
    formEvent.preventDefault()
    setSubmitted({ eventName, direction, steps, windowHours, collapseRepeats, excludeEvents, segmentId })
  }

  return (
    <div className="space-y-6">
      <div>
        <h2 className="text-2xl font-semibold">User path analysis</h2>
        <p className="mt-1 text-sm text-slate-600">
          Forward paths start at an event. Reverse paths end at an event. The graph is built only from stored events in this organization.
        </p>
      </div>
      <form onSubmit={onSubmit} className="grid gap-3 rounded-xl border border-slate-200 bg-white p-5 md:grid-cols-2">
        <label className="block text-sm">
          <span className="mb-1 block font-medium">Anchor event</span>
          <input className="w-full rounded-md border border-slate-300 px-3 py-2" value={eventName} onChange={(e) => setEventName(e.target.value)} required />
        </label>
        <label className="block text-sm">
          <span className="mb-1 block font-medium">Path type</span>
          <select className="w-full rounded-md border border-slate-300 px-3 py-2" value={direction} onChange={(e) => setDirection(e.target.value)}>
            <option value="FORWARD">Starting with</option>
            <option value="REVERSE">Ending with</option>
          </select>
        </label>
        <label className="block text-sm">
          <span className="mb-1 block font-medium">Steps</span>
          <input className="w-full rounded-md border border-slate-300 px-3 py-2" type="number" min={1} max={15} value={steps} onChange={(e) => setSteps(e.target.value)} />
        </label>
        <label className="block text-sm">
          <span className="mb-1 block font-medium">Window hours</span>
          <input className="w-full rounded-md border border-slate-300 px-3 py-2" type="number" min={1} max={720} value={windowHours} onChange={(e) => setWindowHours(e.target.value)} />
        </label>
        <label className="block text-sm">
          <span className="mb-1 block font-medium">Segment filter</span>
          <select className="w-full rounded-md border border-slate-300 px-3 py-2" value={segmentId} onChange={(e) => setSegmentId(e.target.value)}>
            <option value="">All customers</option>
            {(segments.data ?? []).map((segment) => (
              <option key={segment.segmentId} value={segment.segmentId}>{segment.name}</option>
            ))}
          </select>
        </label>
        <label className="block text-sm">
          <span className="mb-1 block font-medium">Exclude events, comma separated</span>
          <input className="w-full rounded-md border border-slate-300 px-3 py-2" value={excludeEvents} onChange={(e) => setExcludeEvents(e.target.value)} />
        </label>
        <label className="flex items-center gap-2 text-sm md:col-span-2">
          <input type="checkbox" checked={collapseRepeats} onChange={(e) => setCollapseRepeats(e.target.checked)} />
          Hide repeated consecutive events
        </label>
        {events.data && events.data.eventCounts.length > 0 && (
          <p className="text-sm text-slate-500 md:col-span-2">Stored event names: {events.data.eventCounts.map((row) => row.name).join(', ')}</p>
        )}
        <button className="rounded-md bg-teal-700 px-4 py-2 text-white md:col-span-2">Run path analysis</button>
      </form>
      {paths.isError && <p className="text-sm text-red-600">{apiErrorMessage(paths.error)}</p>}
      {paths.data && (
        <>
          <p className="text-sm text-slate-600">{paths.data.startingCustomers} customers matched the anchor event.</p>
          <SankeyChart data={paths.data} />
          <section className="overflow-x-auto rounded-xl border border-slate-200 bg-white">
            <table className="w-full min-w-[520px] text-left text-sm">
              <thead className="bg-slate-50 text-slate-500">
                <tr>
                  <th className="px-4 py-3">From</th>
                  <th className="px-4 py-3">To</th>
                  <th className="px-4 py-3">Customers</th>
                </tr>
              </thead>
              <tbody>
                {paths.data.links.map((link) => (
                  <tr key={`${link.source}-${link.target}`} className="border-t border-slate-100">
                    <td className="px-4 py-3">{link.source}</td>
                    <td className="px-4 py-3">{link.target}</td>
                    <td className="px-4 py-3">{link.customers}</td>
                  </tr>
                ))}
              </tbody>
            </table>
            {paths.data.links.length === 0 && <p className="p-4 text-sm text-slate-500">No stored paths were found for this query.</p>}
          </section>
        </>
      )}
    </div>
  )
}

function SankeyChart({ data }: { data: PathAnalytics }) {
  const layout = useMemo(() => layoutSankey(data), [data])
  if (data.nodes.length === 0) {
    return <p className="text-sm text-slate-500">No stored paths were found for this query.</p>
  }
  return (
    <section className="overflow-x-auto rounded-xl border border-slate-200 bg-white p-4">
      <svg viewBox={`0 0 ${layout.width} ${layout.height}`} className="h-[420px] w-full min-w-[720px]">
        {layout.links.map((link) => (
          <path key={`${link.source}-${link.target}`} d={link.d} fill="none" stroke="#0f766e" strokeOpacity="0.35" strokeWidth={link.width}>
            <title>{`${link.source} → ${link.target}: ${link.customers}`}</title>
          </path>
        ))}
        {layout.nodes.map((node) => (
          <g key={node.id}>
            <rect x={node.x} y={node.y} width={node.width} height={node.height} rx="4" fill={node.dropOff ? '#94a3b8' : node.entry ? '#64748b' : '#0f766e'} />
            <text x={node.x} y={Math.max(12, node.y - 6)} className="fill-slate-700 text-[11px]">
              {node.eventName} · {node.customers}
            </text>
            <title>{`${node.eventName}: ${node.customers} customers`}</title>
          </g>
        ))}
      </svg>
    </section>
  )
}

function layoutSankey(data: PathAnalytics) {
  const steps = Math.max(...data.nodes.map((node) => node.step), 0) + 1
  const width = Math.max(720, steps * 180)
  const height = 420
  const columnWidth = 18
  const gap = 16
  const nodesByStep = Array.from({ length: steps }, (_, step) => data.nodes.filter((node) => node.step === step))
  const positioned = nodesByStep.flatMap((nodes, step) => {
    const total = nodes.reduce((sum, node) => sum + node.customers, 0) || 1
    let y = 24
    return nodes.map((node) => {
      const nodeHeight = Math.max(18, ((height - 48 - gap * Math.max(nodes.length - 1, 0)) * node.customers) / total)
      const item = {
        ...node,
        x: 24 + step * ((width - 160) / Math.max(steps - 1, 1)),
        y,
        width: columnWidth,
        height: nodeHeight,
      }
      y += nodeHeight + gap
      return item
    })
  })
  const byId = new Map(positioned.map((node) => [node.id, node]))
  const maxLink = Math.max(...data.links.map((link) => link.customers), 1)
  const links = data.links.flatMap((link) => {
    const source = byId.get(link.source)
    const target = byId.get(link.target)
    if (!source || !target) {
      return []
    }
    const x1 = source.x + source.width
    const y1 = source.y + source.height / 2
    const x2 = target.x
    const y2 = target.y + target.height / 2
    const mid = (x1 + x2) / 2
    return [{
      ...link,
      width: Math.max(2, (link.customers / maxLink) * 18),
      d: `M ${x1} ${y1} C ${mid} ${y1}, ${mid} ${y2}, ${x2} ${y2}`,
    }]
  })
  return { width, height, nodes: positioned, links }
}
