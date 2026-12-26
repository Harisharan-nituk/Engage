import { useEffect, useMemo, useState, type DragEvent, type FormEvent } from 'react'
import { Link, useNavigate, useParams } from 'react-router-dom'
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { api, apiErrorMessage } from '../api/client'
import type { ApiResponse, Campaign, Journey, Segment } from '../api/types'
import { useAuth } from '../auth/AuthContext'

const CHANNELS = ['EMAIL', 'SMS', 'PUSH', 'WHATSAPP', 'IN_APP', 'WEB_PUSH', 'CARDS', 'ON_SITE', 'RCS'] as const
const BLOCK_TYPES = [
  { type: 'heading', label: 'Heading' },
  { type: 'paragraph', label: 'Paragraph' },
  { type: 'button', label: 'Button' },
  { type: 'coupon', label: 'Coupon' },
  { type: 'token', label: 'Personalization' },
] as const

type ContentBlock = {
  id: string
  type: string
  text: string
  href?: string
}

type JourneyStepDraft = {
  id: string
  type: 'WAIT' | 'CAMPAIGN' | 'EVENT' | 'CONDITION'
  waitHours: string
  campaignId: string
  eventName: string
}

const STEP_TYPES: JourneyStepDraft['type'][] = ['WAIT', 'CAMPAIGN', 'EVENT', 'CONDITION']

function newId() {
  return Math.random().toString(36).slice(2, 10)
}

function composeBody(blocks: ContentBlock[]) {
  return blocks.map((block) => {
    if (block.type === 'heading') return `# ${block.text}`
    if (block.type === 'button') return `[${block.text}](${block.href || 'https://example.test'})`
    if (block.type === 'coupon') return '{{coupon}}'
    if (block.type === 'token') return block.text || '{{firstName}}'
    return block.text
  }).filter((line) => line.trim()).join('\n\n')
}

function moveItem<T>(items: T[], from: number, to: number) {
  if (from === to || from < 0 || to < 0 || from >= items.length || to >= items.length) {
    return items
  }
  const next = [...items]
  const [item] = next.splice(from, 1)
  next.splice(to, 0, item)
  return next
}

export function CampaignEditorPage() {
  const { campaignId } = useParams()
  const navigate = useNavigate()
  const queryClient = useQueryClient()
  const { hasPermission } = useAuth()
  const [error, setError] = useState('')
  const [name, setName] = useState('')
  const [channel, setChannel] = useState('EMAIL')
  const [segmentId, setSegmentId] = useState('')
  const [subject, setSubject] = useState('')
  const [blocks, setBlocks] = useState<ContentBlock[]>([
    { id: newId(), type: 'heading', text: 'Welcome' },
    { id: newId(), type: 'paragraph', text: 'Hello {{firstName}}' },
  ])
  const [loadedId, setLoadedId] = useState('')

  const segments = useQuery({
    queryKey: ['segments'],
    enabled: hasPermission('segments:read'),
    queryFn: async () => (await api.get<ApiResponse<Segment[]>>('/api/v1/segments')).data.data,
  })
  const existing = useQuery({
    queryKey: ['campaign', campaignId],
    enabled: Boolean(campaignId),
    queryFn: async () => (await api.get<ApiResponse<Campaign>>(`/api/v1/campaigns/${campaignId}`)).data.data,
  })

  useEffect(() => {
    if (!existing.data || loadedId === existing.data.campaignId) return
    setName(existing.data.name)
    setChannel(existing.data.channel)
    setSegmentId(existing.data.segmentId)
    setSubject(existing.data.subject ?? '')
    if (existing.data.contentBlocks?.length) {
      setBlocks(existing.data.contentBlocks.map((block, index) => ({
        id: `stored-${index}`,
        type: block.type || 'paragraph',
        text: block.text || '',
        href: block.href,
      })))
    } else if (existing.data.body) {
      setBlocks([{ id: 'stored-body', type: 'paragraph', text: existing.data.body }])
    }
    setLoadedId(existing.data.campaignId)
  }, [existing.data, loadedId])

  const body = useMemo(() => composeBody(blocks) || 'Message', [blocks])

  const save = useMutation({
    mutationFn: async () => {
      const payload = {
        name,
        channel,
        segmentId,
        subject: subject || undefined,
        body,
        contentBlocks: blocks.map((block) => ({ type: block.type, text: block.text, href: block.href || '' })),
      }
      if (campaignId) {
        return (await api.patch<ApiResponse<Campaign>>(`/api/v1/campaigns/${campaignId}`, payload)).data.data
      }
      return (await api.post<ApiResponse<Campaign>>('/api/v1/campaigns', payload)).data.data
    },
    onSuccess: (campaign) => {
      queryClient.invalidateQueries({ queryKey: ['campaigns'] })
      queryClient.invalidateQueries({ queryKey: ['campaign', campaign.campaignId] })
      navigate(`/campaigns/${campaign.campaignId}`)
    },
    onError: (err) => setError(apiErrorMessage(err)),
  })

  function addBlock(type: string, at?: number) {
    const block: ContentBlock = {
      id: newId(),
      type,
      text: type === 'heading' ? 'New heading' : type === 'button' ? 'Shop now' : type === 'coupon' ? '{{coupon}}' : type === 'token' ? '{{firstName}}' : 'New paragraph',
      href: type === 'button' ? 'https://example.test' : undefined,
    }
    setBlocks((current) => {
      if (at == null || at >= current.length) return [...current, block]
      const next = [...current]
      next.splice(at, 0, block)
      return next
    })
  }

  function onPaletteDrag(event: DragEvent, type: string) {
    event.dataTransfer.setData('application/x-engage-block', type)
    event.dataTransfer.effectAllowed = 'copy'
  }

  function onCanvasDrop(event: DragEvent, at?: number) {
    event.preventDefault()
    const type = event.dataTransfer.getData('application/x-engage-block')
    const from = event.dataTransfer.getData('application/x-engage-index')
    if (type) {
      addBlock(type, at)
      return
    }
    if (from !== '') {
      setBlocks((current) => moveItem(current, Number(from), at ?? current.length - 1))
    }
  }

  function onSubmit(event: FormEvent) {
    event.preventDefault()
    setError('')
    save.mutate()
  }

  return (
    <div className="space-y-6">
      <div>
        <Link to="/campaigns" className="text-sm text-teal-800 hover:underline">Back to campaigns</Link>
        <h2 className="mt-2 text-2xl font-semibold">Campaign visual editor</h2>
        <p className="mt-1 text-sm text-slate-600">Drag content blocks onto the canvas, reorder them, and save a stored draft. The message body is composed from the blocks you drop.</p>
      </div>
      <form onSubmit={onSubmit} className="grid gap-4 lg:grid-cols-[220px_1fr]">
        <aside className="rounded-xl border border-slate-200 bg-white p-4">
          <h3 className="text-sm font-semibold">Blocks</h3>
          <p className="mt-1 text-xs text-slate-500">Drag a block onto the canvas.</p>
          <div className="mt-3 space-y-2">
            {BLOCK_TYPES.map((block) => (
              <button
                key={block.type}
                type="button"
                draggable
                onDragStart={(event) => onPaletteDrag(event, block.type)}
                onClick={() => addBlock(block.type)}
                className="block w-full cursor-grab rounded-md border border-slate-300 bg-slate-50 px-3 py-2 text-left text-sm"
              >
                {block.label}
              </button>
            ))}
          </div>
        </aside>
        <div className="space-y-4">
          <div className="grid gap-3 rounded-xl border border-slate-200 bg-white p-4 md:grid-cols-2">
            <input className="rounded-md border border-slate-300 px-3 py-2" placeholder="Campaign name" value={name} onChange={(e) => setName(e.target.value)} required />
            <select className="rounded-md border border-slate-300 px-3 py-2" value={channel} onChange={(e) => setChannel(e.target.value)}>
              {CHANNELS.map((item) => <option key={item} value={item}>{item.replaceAll('_', ' ')}</option>)}
            </select>
            <select className="rounded-md border border-slate-300 px-3 py-2 md:col-span-2" value={segmentId} onChange={(e) => setSegmentId(e.target.value)} required>
              <option value="">Select an audience segment</option>
              {(segments.data ?? []).map((segment) => (
                <option key={segment.segmentId} value={segment.segmentId}>{segment.name} · {segment.memberCount} members</option>
              ))}
            </select>
            <input className="rounded-md border border-slate-300 px-3 py-2 md:col-span-2" placeholder="Subject" value={subject} onChange={(e) => setSubject(e.target.value)} />
          </div>
          <div
            className="min-h-72 rounded-xl border-2 border-dashed border-teal-700/40 bg-white p-4"
            onDragOver={(event) => event.preventDefault()}
            onDrop={(event) => onCanvasDrop(event)}
          >
            <h3 className="text-sm font-semibold">Canvas</h3>
            <div className="mt-3 space-y-3">
              {blocks.map((block, index) => (
                <article
                  key={block.id}
                  draggable
                  onDragStart={(event) => event.dataTransfer.setData('application/x-engage-index', String(index))}
                  onDragOver={(event) => event.preventDefault()}
                  onDrop={(event) => onCanvasDrop(event, index)}
                  className="rounded-md border border-slate-200 bg-slate-50 p-3"
                >
                  <div className="flex items-center justify-between text-xs uppercase tracking-wide text-slate-500">
                    <span>{block.type}</span>
                    <div className="flex gap-2">
                      <button type="button" onClick={() => setBlocks(moveItem(blocks, index, index - 1))}>Up</button>
                      <button type="button" onClick={() => setBlocks(moveItem(blocks, index, index + 1))}>Down</button>
                      <button type="button" onClick={() => setBlocks(blocks.filter((item) => item.id !== block.id))}>Remove</button>
                    </div>
                  </div>
                  <input className="mt-2 w-full rounded-md border border-slate-300 px-3 py-2 text-sm" value={block.text} onChange={(e) => setBlocks(blocks.map((item) => item.id === block.id ? { ...item, text: e.target.value } : item))} />
                  {block.type === 'button' && (
                    <input className="mt-2 w-full rounded-md border border-slate-300 px-3 py-2 text-sm" value={block.href ?? ''} onChange={(e) => setBlocks(blocks.map((item) => item.id === block.id ? { ...item, href: e.target.value } : item))} />
                  )}
                </article>
              ))}
              {blocks.length === 0 && <p className="text-sm text-slate-500">Drop a block here to start the message.</p>}
            </div>
          </div>
          <section className="rounded-xl border border-slate-200 bg-white p-4">
            <h3 className="text-sm font-semibold">Stored body preview</h3>
            <pre className="mt-2 whitespace-pre-wrap text-sm">{body}</pre>
          </section>
          <button className="rounded-md bg-teal-700 px-4 py-2 text-white" disabled={!segmentId || save.isPending}>Save draft</button>
          {error && <p className="text-sm text-red-600">{error}</p>}
        </div>
      </form>
    </div>
  )
}

export function JourneyEditorPage() {
  const { journeyId } = useParams()
  const navigate = useNavigate()
  const queryClient = useQueryClient()
  const { hasPermission } = useAuth()
  const [error, setError] = useState('')
  const [name, setName] = useState('')
  const [segmentId, setSegmentId] = useState('')
  const [steps, setSteps] = useState<JourneyStepDraft[]>([
    { id: newId(), type: 'WAIT', waitHours: '24', campaignId: '', eventName: '' },
  ])
  const [selected, setSelected] = useState(0)
  const [loadedId, setLoadedId] = useState('')

  const segments = useQuery({
    queryKey: ['segments'],
    enabled: hasPermission('segments:read'),
    queryFn: async () => (await api.get<ApiResponse<Segment[]>>('/api/v1/segments')).data.data,
  })
  const campaigns = useQuery({
    queryKey: ['campaigns'],
    enabled: hasPermission('campaigns:read'),
    queryFn: async () => (await api.get<ApiResponse<Campaign[]>>('/api/v1/campaigns')).data.data,
  })
  const existing = useQuery({
    queryKey: ['journey', journeyId],
    enabled: Boolean(journeyId),
    queryFn: async () => (await api.get<ApiResponse<Journey>>(`/api/v1/journeys/${journeyId}`)).data.data,
  })

  useEffect(() => {
    if (!existing.data || loadedId === existing.data.journeyId) return
    setName(existing.data.name)
    setSegmentId(existing.data.segmentId)
    setSteps(existing.data.steps.map((step) => ({
      id: newId(),
      type: (step.type as JourneyStepDraft['type']) || 'WAIT',
      waitHours: String(step.waitHours ?? 24),
      campaignId: step.campaignId ?? '',
      eventName: step.eventName ?? '',
    })))
    setLoadedId(existing.data.journeyId)
  }, [existing.data, loadedId])

  const save = useMutation({
    mutationFn: async () => {
      const payload = {
        name,
        segmentId,
        steps: steps.map((step) => ({
          type: step.type,
          waitHours: step.type === 'WAIT' ? Number(step.waitHours) : undefined,
          campaignId: step.type === 'CAMPAIGN' ? step.campaignId : undefined,
          eventName: step.type === 'EVENT' || step.type === 'CONDITION' ? step.eventName : undefined,
        })),
      }
      if (journeyId) {
        return (await api.patch<ApiResponse<Journey>>(`/api/v1/journeys/${journeyId}`, payload)).data.data
      }
      return (await api.post<ApiResponse<Journey>>('/api/v1/journeys', payload)).data.data
    },
    onSuccess: (journey) => {
      queryClient.invalidateQueries({ queryKey: ['journeys'] })
      queryClient.invalidateQueries({ queryKey: ['journey', journey.journeyId] })
      navigate(`/journeys/${journey.journeyId}`)
    },
    onError: (err) => setError(apiErrorMessage(err)),
  })

  function addStep(type: JourneyStepDraft['type'], at?: number) {
    const step: JourneyStepDraft = { id: newId(), type, waitHours: '24', campaignId: '', eventName: type === 'EVENT' || type === 'CONDITION' ? 'Order Placed' : '' }
    setSteps((current) => {
      const next = [...current]
      const index = at == null ? next.length : at
      next.splice(index, 0, step)
      setSelected(index)
      return next
    })
  }

  function onCanvasDrop(event: DragEvent, at?: number) {
    event.preventDefault()
    const type = event.dataTransfer.getData('application/x-engage-step') as JourneyStepDraft['type']
    const from = event.dataTransfer.getData('application/x-engage-index')
    if (type && STEP_TYPES.includes(type)) {
      addStep(type, at)
      return
    }
    if (from !== '') {
      setSteps((current) => moveItem(current, Number(from), at ?? current.length - 1))
    }
  }

  const current = steps[selected]

  return (
    <div className="space-y-6">
      <div>
        <Link to="/journeys" className="text-sm text-teal-800 hover:underline">Back to journeys</Link>
        <h2 className="mt-2 text-2xl font-semibold">Journey visual editor</h2>
        <p className="mt-1 text-sm text-slate-600">Drag wait, campaign, event, and condition steps onto the flow. Reorder by dragging a step, then save the draft.</p>
      </div>
      <form
        className="grid gap-4 lg:grid-cols-[220px_1fr_260px]"
        onSubmit={(event) => {
          event.preventDefault()
          setError('')
          save.mutate()
        }}
      >
        <aside className="rounded-xl border border-slate-200 bg-white p-4">
          <h3 className="text-sm font-semibold">Steps</h3>
          <div className="mt-3 space-y-2">
            {STEP_TYPES.map((type) => (
              <button
                key={type}
                type="button"
                draggable
                onDragStart={(event) => event.dataTransfer.setData('application/x-engage-step', type)}
                onClick={() => addStep(type)}
                className="block w-full cursor-grab rounded-md border border-slate-300 bg-slate-50 px-3 py-2 text-left text-sm"
              >
                {type}
              </button>
            ))}
          </div>
        </aside>
        <div className="space-y-4">
          <div className="grid gap-3 rounded-xl border border-slate-200 bg-white p-4 md:grid-cols-2">
            <input className="rounded-md border border-slate-300 px-3 py-2" placeholder="Journey name" value={name} onChange={(e) => setName(e.target.value)} required />
            <select className="rounded-md border border-slate-300 px-3 py-2" value={segmentId} onChange={(e) => setSegmentId(e.target.value)} required>
              <option value="">Select an entry segment</option>
              {(segments.data ?? []).map((segment) => (
                <option key={segment.segmentId} value={segment.segmentId}>{segment.name} · {segment.memberCount} members</option>
              ))}
            </select>
          </div>
          <div
            className="min-h-72 rounded-xl border-2 border-dashed border-teal-700/40 bg-white p-4"
            onDragOver={(event) => event.preventDefault()}
            onDrop={(event) => onCanvasDrop(event)}
          >
            <p className="text-xs uppercase tracking-wide text-slate-500">Entry segment</p>
            <p className="text-sm font-medium">{(segments.data ?? []).find((item) => item.segmentId === segmentId)?.name || 'Choose a stored segment'}</p>
            <ol className="mt-4 space-y-3">
              {steps.map((step, index) => (
                <li key={step.id}>
                  <div className="mx-auto mb-2 h-6 w-px bg-slate-300" />
                  <button
                    type="button"
                    draggable
                    onDragStart={(event) => event.dataTransfer.setData('application/x-engage-index', String(index))}
                    onDragOver={(event) => event.preventDefault()}
                    onDrop={(event) => onCanvasDrop(event, index)}
                    onClick={() => setSelected(index)}
                    className={`block w-full rounded-md border px-4 py-3 text-left ${selected === index ? 'border-teal-700 bg-teal-50' : 'border-slate-200 bg-slate-50'}`}
                  >
                    <p className="text-xs uppercase tracking-wide text-slate-500">Step {index + 1}</p>
                    <p className="font-medium">{step.type}{step.type === 'WAIT' ? ` · ${step.waitHours}h` : ''}{step.eventName ? ` · ${step.eventName}` : ''}{step.campaignId ? ` · ${step.campaignId}` : ''}</p>
                  </button>
                </li>
              ))}
            </ol>
          </div>
          <button className="rounded-md bg-teal-700 px-4 py-2 text-white" disabled={!segmentId || steps.length === 0 || save.isPending}>Save journey draft</button>
          {error && <p className="text-sm text-red-600">{error}</p>}
        </div>
        <aside className="rounded-xl border border-slate-200 bg-white p-4">
          <h3 className="text-sm font-semibold">Selected step</h3>
          {current ? (
            <div className="mt-3 space-y-3">
              <select className="w-full rounded-md border border-slate-300 px-3 py-2" value={current.type} onChange={(e) => setSteps(steps.map((step, index) => index === selected ? { ...step, type: e.target.value as JourneyStepDraft['type'] } : step))}>
                {STEP_TYPES.map((type) => <option key={type} value={type}>{type}</option>)}
              </select>
              {current.type === 'WAIT' && (
                <input className="w-full rounded-md border border-slate-300 px-3 py-2" type="number" min={1} value={current.waitHours} onChange={(e) => setSteps(steps.map((step, index) => index === selected ? { ...step, waitHours: e.target.value } : step))} />
              )}
              {current.type === 'CAMPAIGN' && (
                <select className="w-full rounded-md border border-slate-300 px-3 py-2" value={current.campaignId} onChange={(e) => setSteps(steps.map((step, index) => index === selected ? { ...step, campaignId: e.target.value } : step))} required>
                  <option value="">Select a stored campaign</option>
                  {(campaigns.data ?? []).map((campaign) => (
                    <option key={campaign.campaignId} value={campaign.campaignId}>{campaign.name}</option>
                  ))}
                </select>
              )}
              {(current.type === 'EVENT' || current.type === 'CONDITION') && (
                <input className="w-full rounded-md border border-slate-300 px-3 py-2" placeholder="Event name" value={current.eventName} onChange={(e) => setSteps(steps.map((step, index) => index === selected ? { ...step, eventName: e.target.value } : step))} required />
              )}
              <div className="flex gap-2">
                <button type="button" className="rounded-md border border-slate-300 px-3 py-1 text-sm" onClick={() => setSteps(moveItem(steps, selected, selected - 1))}>Move up</button>
                <button type="button" className="rounded-md border border-slate-300 px-3 py-1 text-sm" onClick={() => setSteps(moveItem(steps, selected, selected + 1))}>Move down</button>
                <button type="button" className="rounded-md border border-slate-300 px-3 py-1 text-sm" onClick={() => setSteps(steps.filter((_, index) => index !== selected))}>Remove</button>
              </div>
            </div>
          ) : <p className="mt-2 text-sm text-slate-500">Drop or select a step.</p>}
        </aside>
      </form>
    </div>
  )
}
