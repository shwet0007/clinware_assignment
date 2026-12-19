import { useEffect, useRef, useState } from 'react';
import * as api from './api.js';

function valid(value) {
  if (value.length > 20 || !/^(?:0|-?[1-9][0-9]*)$/.test(value)) return false;
  const n = BigInt(value);
  return n >= -9223372036854775808n && n <= 9223372036854775807n;
}

function Layers() {
  return <svg width="28" height="28" viewBox="0 0 24 24" fill="none" stroke="currentColor"
    strokeWidth="1.7" strokeLinejoin="round" strokeLinecap="round" aria-hidden="true">
    <path d="M2 7 12 2 22 7 12 12Z M2 12l10 5 10-5 M2 17l10 5 10-5" />
  </svg>;
}

export default function App() {
  const [stack, setStack] = useState(null);
  const [input, setInput] = useState('');
  const [busy, setBusy] = useState('Loading');
  const [error, setError] = useState('');
  const [notice, setNotice] = useState('');
  const active = useRef(null);
  const field = useRef(null);
  const list = useRef(null);

  async function run(action, value) {
    // Lock immediately, even before React renders disabled controls.
    if (active.current) return;
    const controller = new AbortController();
    active.current = controller;
    const { signal } = controller;
    setBusy(action);
    setError('');
    setNotice('');
    try {
      if (action === 'Loading') {
        const current = await api.getState(signal);
        if (!signal.aborted) setStack(current);
        return;
      }
      const result = action === 'Pushing' ? await api.push(value, signal)
        : action === 'Popping' ? await api.pop(signal) : await api.clear(signal);
      if (signal.aborted) return;
      setStack(result.state ?? result);
      if (action === 'Pushing') setInput('');
      setNotice(action === 'Pushing' ? 'Pushed ' + value
        : action === 'Popping' ? 'Popped ' + result.popped : 'Stack cleared');
    } catch (failure) {
      if (signal.aborted) return;
      setError(failure instanceof TypeError ? 'Could not reach the server.' : failure.message);
      setStack(null);
      // A lost response may hide a committed change. Read back, never replay.
      if (action !== 'Loading') {
        try {
          const current = await api.getState(signal);
          if (!signal.aborted) setStack(current);
        } catch {
          // Leave actions locked until a manual refresh succeeds.
        }
      }
    } finally {
      if (!signal.aborted) {
        active.current = null;
        setBusy('');
      }
    }
  }

  useEffect(() => {
    run('Loading');
    return () => {
      active.current?.abort();
      active.current = null;
    };
  }, []);

  useEffect(() => {
    if (list.current) list.current.scrollTop = 0;
  }, [stack]);

  useEffect(() => {
    if (!busy && notice.startsWith('Pushed')) field.current?.focus();
  }, [busy, notice]);

  function submit(event) {
    event.preventDefault();
    if (active.current || !stack) return;
    if (!valid(input)) {
      setNotice('');
      setError('Enter a signed 64-bit integer without spaces, +, leading zeros or −0.');
      field.current.focus();
      return;
    }
    run('Pushing', input);
  }

  const locked = !!busy || !stack;
  return (
    <main className="max-w-5xl mx-auto px-4 sm:px-8 py-8 sm:py-14">
      <header className="flex items-center gap-4 mb-8">
        <div className="bg-indigo-600 text-white p-3 rounded-2xl"><Layers /></div>
        <div><h1 className="text-3xl font-bold tracking-tight">Stack Inspector</h1>
          <p className="text-slate-600 text-sm mt-1">Visualize and manage signed 64-bit integers.</p></div>
      </header>
      <dl className="grid gap-4 lg:grid-cols-3 mb-5">
        {[['Stack Size', stack?.size], ['Top Element', stack?.top], ['Minimum Value', stack?.min]].map(([label, value]) =>
          <div className="panel flex lg:block items-center justify-between flex-wrap gap-2" key={label}>
            <dt className="text-sm font-medium text-slate-600">{label}</dt>
            <dd className={'font-mono lg:mt-2 font-semibold break-all ' +
              (value?.length > 16 ? 'text-lg' : 'text-2xl') +
              (label === 'Minimum Value' ? ' text-emerald-700' : '')}>{value ?? '—'}</dd>
          </div>)}
      </dl>
      <div className="grid gap-5 md:grid-cols-[2fr_3fr] items-start">
        <section className="panel min-w-0">
          <h2>Operations</h2>
          <form onSubmit={submit}>
            <label className="text-sm font-medium" htmlFor="value">Integer value</label>
            <input id="value" ref={field} type="text" autoComplete="off" disabled={locked}
              className="mt-2 w-full rounded-lg border border-slate-300 px-3 py-3 font-mono"
              placeholder="e.g. -42"
              value={input} onChange={e => { setInput(e.target.value); setError(''); setNotice(''); }}
              onKeyDown={e => { if (e.key === 'Enter' && e.repeat) e.preventDefault(); }}
              onPaste={e => {
                const text = e.clipboardData.getData('text');
                if (/[\r\n]/.test(text)) {
                  e.preventDefault();
                  setNotice('');
                  setError('Paste a single integer without line breaks.');
                }
              }} />
            <p className="text-xs text-slate-600 mt-2 mb-5">Signed 64-bit integer. Press Enter to push.</p>
            <button disabled={locked} className="w-full bg-indigo-600 text-white hover:bg-indigo-700">Push</button>
          </form>
          <div className="flex gap-3 mt-3">
            <button disabled={locked || !stack.size} onClick={() => run('Popping')}
              className="flex-1 bg-slate-100 hover:bg-slate-200">Pop</button>
            <button disabled={locked || !stack.size} onClick={() => run('Clearing')}
              className="flex-1 text-rose-700 bg-rose-50 hover:bg-rose-100">Clear Stack</button>
          </div>
          <div role="status" className="mt-4 text-sm wrap-anywhere">
            {busy && <p>{busy}…</p>}
            {notice && <p className="text-emerald-800">{notice}</p>}
            {error && <p className="text-rose-700">{error}</p>}
            {!stack && !busy && <p>Current state unknown. <button className="underline" onClick={() => run('Loading')}>Retry</button></p>}
          </div>
        </section>
        <section className="panel min-w-0">
          <h2>Stack</h2>
          {!stack ? <p>{busy ? 'Checking state…' : 'State unavailable'}</p> : !stack.size ?
            <div className="grid justify-items-center py-16 bg-slate-50 rounded-xl border border-dashed border-slate-300">
              <div className="text-indigo-500 mb-4"><Layers /></div>
              <strong>Your stack is empty</strong>
              <p className="text-sm text-slate-600 mt-1">Push a value to get started.</p>
            </div> :
            <ol ref={list} className="max-h-[55vh] overflow-auto space-y-2" aria-label="Stack, top first">
              {stack.items.slice().reverse().map((value, i) =>
                <li key={stack.size - i} className={'flex flex-wrap items-center gap-2 border rounded-lg p-3 ' +
                  (value === stack.min ? 'bg-emerald-50 border-emerald-300' : 'bg-slate-50 border-slate-200')}>
                  <code className="mr-auto font-semibold break-all">{value}</code>
                  {i === 0 && <span className="bg-indigo-600">TOP</span>}
                  {value === stack.min && <span className="bg-emerald-700">MIN</span>}
                </li>)}
            </ol>}
        </section>
      </div>
    </main>
  );
}
