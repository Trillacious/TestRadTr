import React, { useMemo, useState } from 'react';
import {
  ChevronLeft,
  ChevronRight,
  ExternalLink,
  FileText,
  Search,
  Share2,
  X,
} from 'lucide-react';
import type { JailReportDocument, JailReportRecord } from '../types/models';
import {
  buildJailReportUrlCandidates,
  dateKeyFromYmd,
  parseJailReportPages,
} from '../utils/jailReportParser';

interface JailScreenProps {
  archive: Record<string, JailReportDocument>;
  onSaveDocument: (doc: JailReportDocument) => void;
  onNotify: (msg: string) => void;
}

const CARD_SWATCHES = ['#facc15', '#22c55e', '#38bdf8', '#fb7185', '#a78bfa', '#fb923c'];

function shiftDate(ymd: { y: number; m: number; d: number }, deltaDays: number) {
  const dt = new Date(ymd.y, ymd.m - 1, ymd.d);
  dt.setDate(dt.getDate() + deltaDays);
  return { y: dt.getFullYear(), m: dt.getMonth() + 1, d: dt.getDate() };
}

function downloadShareCardPng(record: JailReportRecord, accentHex: string) {
  const canvas = document.createElement('canvas');
  canvas.width = 960;
  canvas.height = 600;
  const ctx = canvas.getContext('2d');
  if (!ctx) return;

  ctx.fillStyle = '#07080a';
  ctx.fillRect(0, 0, canvas.width, canvas.height);

  ctx.fillStyle = accentHex;
  ctx.fillRect(0, 0, canvas.width, 16);

  ctx.fillStyle = accentHex;
  ctx.font = 'bold 26px Space Grotesk, sans-serif';
  ctx.fillText('BRADLEY COUNTY · JUST BUSTED RECORD', 48, 72);

  ctx.fillStyle = '#f7f7f2';
  ctx.font = 'bold 46px Space Grotesk, sans-serif';
  ctx.fillText(record.name.slice(0, 32), 48, 138);

  ctx.fillStyle = '#c4c4b5';
  ctx.font = '22px JetBrains Mono, monospace';
  ctx.fillText(`Booking #${record.bookingNumber || 'N/A'}  ·  ${record.bookDateTime || record.dateKey}`, 48, 184);
  ctx.fillText(`Agency: ${record.arrestingAgency || 'N/A'}  ·  Bond: ${record.bond || 'N/A'}`, 48, 224);

  ctx.strokeStyle = 'rgba(255,255,255,0.2)';
  ctx.beginPath();
  ctx.moveTo(48, 256);
  ctx.lineTo(912, 256);
  ctx.stroke();

  ctx.fillStyle = accentHex;
  ctx.font = 'bold 20px Inter, sans-serif';
  ctx.fillText('CHARGES', 48, 298);

  ctx.fillStyle = '#f7f7f2';
  ctx.font = '22px Inter, sans-serif';
  const words = (record.charges || 'No charges listed').split(' ');
  let line = '';
  let y = 338;
  for (const w of words) {
    const test = line ? `${line} ${w}` : w;
    if (ctx.measureText(test).width > 860) {
      ctx.fillText(line, 48, y);
      line = w;
      y += 32;
      if (y > 515) break;
    } else {
      line = test;
    }
  }
  if (line && y <= 515) ctx.fillText(line, 48, y);

  ctx.fillStyle = '#929387';
  ctx.font = '18px Inter, sans-serif';
  ctx.fillText('Trill Safe Hood · Public arrest record summary (presumed innocent until proven guilty).', 48, 560);

  const a = document.createElement('a');
  a.href = canvas.toDataURL('image/png');
  a.download = `jail_${record.bookingNumber || record.dateKey}.png`;
  a.click();
}

export const JailScreen: React.FC<JailScreenProps> = ({ archive, onSaveDocument, onNotify }) => {
  const now = new Date();
  const [selected, setSelected] = useState({ y: now.getFullYear(), m: now.getMonth() + 1, d: now.getDate() });
  const [query, setQuery] = useState('');
  const [importOpen, setImportOpen] = useState(false);
  const [pasteText, setPasteText] = useState('');
  const [detailRecord, setDetailRecord] = useState<JailReportRecord | null>(null);
  const [zoomUrl, setZoomUrl] = useState<string | null>(null);

  const dateKey = dateKeyFromYmd(selected.y, selected.m, selected.d);
  const pdfUrls = buildJailReportUrlCandidates(selected.y, selected.m, selected.d);
  const doc = archive[dateKey] ?? null;

  const syncedDatesCount = Object.keys(archive).length;
  const totalRecordsCount = Object.values(archive).reduce((sum, d) => sum + d.records.length, 0);

  const records = useMemo(() => {
    const base = doc?.records ?? [];
    const q = query.trim().toLowerCase();
    if (!q) return base;
    return base.filter((r) =>
      `${r.name} ${r.bookingNumber} ${r.arrestingAgency} ${r.charges} ${r.bond}`.toLowerCase().includes(q)
    );
  }, [doc, query]);

  const handleImportText = (e: React.FormEvent) => {
    e.preventDefault();
    const parsed = parseJailReportPages([pasteText], dateKey);
    if (parsed.length === 0) {
      onNotify('No offender entries detected. Make sure text includes "Offender\'s Name:".');
      return;
    }
    const newDoc: JailReportDocument = {
      dateKey,
      dateLabel: new Date(selected.y, selected.m - 1, selected.d).toLocaleDateString([], {
        weekday: 'short',
        month: 'short',
        day: 'numeric',
        year: 'numeric',
      }),
      filename: `arrests${selected.m}.${String(selected.d).padStart(2, '0')}.${String(selected.y % 100).padStart(2, '0')}.pdf`,
      sourceUrl: pdfUrls[0],
      isFallbackDate: false,
      daysBackFromToday: 0,
      records: parsed,
    };
    onSaveDocument(newDoc);
    setPasteText('');
    setImportOpen(false);
    onNotify(`Parsed & archived ${parsed.length} booking record(s) for ${dateKey}.`);
  };

  return (
    <div className="max-w-6xl mx-auto px-3 sm:px-6 py-4 space-y-5">
      <header className="flex flex-wrap items-center justify-between gap-3">
        <div>
          <h1 className="font-display font-bold text-2xl" style={{ color: 'var(--txt)' }}>
            Bradley County Just Busted
          </h1>
          <p className="text-xs sm:text-sm" style={{ color: 'var(--dim2)' }}>
            {syncedDatesCount} day(s) cached · {totalRecordsCount} total record(s) on this device
          </p>
        </div>

        <div className="flex flex-wrap items-center gap-2">
          <button
            type="button"
            onClick={() => setImportOpen(true)}
            className="min-h-[42px] px-4 rounded-xl text-xs font-bold flex items-center gap-1.5 cursor-pointer"
            style={{ backgroundColor: 'var(--accent)', color: 'var(--on-accent)' }}
          >
            <FileText className="w-4 h-4" /> Import Report Text
          </button>
          <a
            href={pdfUrls[0]}
            target="_blank"
            rel="noopener noreferrer"
            className="min-h-[42px] px-3.5 rounded-xl border text-xs font-semibold flex items-center gap-1.5"
            style={{ backgroundColor: 'var(--card)', borderColor: 'var(--line)', color: 'var(--txt)' }}
          >
            <ExternalLink className="w-4 h-4" /> Source PDF
          </a>
        </div>
      </header>

      {/* Date Navigator */}
      <div
        className="flex flex-wrap items-center justify-between gap-3 rounded-2xl border p-3"
        style={{ backgroundColor: 'var(--card)', borderColor: 'var(--line)' }}
      >
        <div className="flex items-center gap-2">
          <button
            type="button"
            onClick={() => setSelected((s) => shiftDate(s, -1))}
            aria-label="Previous day"
            className="min-h-[40px] min-w-[40px] rounded-xl border flex items-center justify-center cursor-pointer"
            style={{ borderColor: 'var(--line)', color: 'var(--txt)' }}
          >
            <ChevronLeft className="w-4 h-4" />
          </button>
          <span className="font-mono-tabular font-bold text-sm px-2" style={{ color: 'var(--txt)' }}>
            {dateKey}
          </span>
          <button
            type="button"
            onClick={() => setSelected((s) => shiftDate(s, 1))}
            aria-label="Next day"
            className="min-h-[40px] min-w-[40px] rounded-xl border flex items-center justify-center cursor-pointer"
            style={{ borderColor: 'var(--line)', color: 'var(--txt)' }}
          >
            <ChevronRight className="w-4 h-4" />
          </button>
          <button
            type="button"
            onClick={() => setSelected({ y: now.getFullYear(), m: now.getMonth() + 1, d: now.getDate() })}
            className="min-h-[40px] px-3 rounded-xl border text-xs font-semibold cursor-pointer"
            style={{ borderColor: 'var(--line2)', color: 'var(--accent2)' }}
          >
            Today
          </button>
        </div>

        <label className="relative flex-1 min-w-[200px]">
          <Search className="w-4 h-4 absolute left-3 top-1/2 -translate-y-1/2" style={{ color: 'var(--dim2)' }} />
          <input
            type="search"
            value={query}
            onChange={(e) => setQuery(e.target.value)}
            placeholder="Filter by name, booking #, agency, charge..."
            className="w-full min-h-[40px] rounded-xl border pl-9 pr-3 text-xs bg-transparent"
            style={{ borderColor: 'var(--line)', color: 'var(--txt)' }}
          />
        </label>
      </div>

      {/* Records Grid */}
      {records.length === 0 ? (
        <div
          className="rounded-2xl border border-dashed p-10 text-center space-y-3"
          style={{ backgroundColor: 'var(--card)', borderColor: 'var(--line)' }}
        >
          <p className="font-display font-bold text-base" style={{ color: 'var(--txt)' }}>
            No cached records for {dateKey}
          </p>
          <p className="text-xs max-w-lg mx-auto" style={{ color: 'var(--dim2)' }}>
            Direct PDF downloads from the county CDN are blocked by browser CORS policy. Open the Source PDF link above, copy its text, and click <strong>Import Report Text</strong> to parse and archive every record locally.
          </p>
          <button
            type="button"
            onClick={() => setImportOpen(true)}
            className="min-h-[42px] px-5 rounded-xl text-xs font-bold cursor-pointer"
            style={{ backgroundColor: 'var(--accent)', color: 'var(--on-accent)' }}
          >
            Paste &amp; Parse Report
          </button>
        </div>
      ) : (
        <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
          {records.map((rec, idx) => {
            const swatch = CARD_SWATCHES[idx % CARD_SWATCHES.length];
            return (
              <article
                key={rec.id}
                onClick={() => setDetailRecord(rec)}
                className="rounded-2xl border overflow-hidden cursor-pointer transition-transform hover:scale-[1.01]"
                style={{ backgroundColor: 'var(--card)', borderColor: swatch }}
              >
                <div className="h-2 w-full" style={{ backgroundColor: swatch }} />
                <div className="p-4 space-y-2">
                  <div className="flex items-start justify-between gap-2">
                    <div className="min-w-0">
                      <h2 className="font-display font-bold text-lg truncate" style={{ color: 'var(--txt)' }}>
                        {rec.name}
                      </h2>
                      <p className="text-xs font-mono-tabular" style={{ color: 'var(--dim2)' }}>
                        #{rec.bookingNumber || 'N/A'} · {rec.arrestingAgency || 'Agency N/A'}
                      </p>
                    </div>
                    <span
                      className="px-2.5 py-1 rounded-lg text-xs font-bold font-mono-tabular shrink-0"
                      style={{ backgroundColor: swatch, color: '#050505' }}
                    >
                      {rec.bond || 'No Bond'}
                    </span>
                  </div>
                  <p className="text-xs line-clamp-3" style={{ color: 'var(--dim)' }}>
                    {rec.charges || 'Charges not listed.'}
                  </p>
                </div>
              </article>
            );
          })}
        </div>
      )}

      {/* Import Modal */}
      {importOpen && (
        <div className="fixed inset-0 z-50 flex items-center justify-center p-4 bg-black/70 backdrop-blur-sm">
          <form
            onSubmit={handleImportText}
            className="w-full max-w-xl rounded-2xl border p-5 space-y-4"
            style={{ backgroundColor: 'var(--bg2)', borderColor: 'var(--line)' }}
          >
            <div className="flex items-center justify-between">
              <h2 className="font-display font-bold text-lg" style={{ color: 'var(--txt)' }}>
                Import Just Busted Text ({dateKey})
              </h2>
              <button type="button" onClick={() => setImportOpen(false)} className="cursor-pointer" style={{ color: 'var(--dim)' }}>
                <X className="w-5 h-5" />
              </button>
            </div>
            <textarea
              value={pasteText}
              onChange={(e) => setPasteText(e.target.value)}
              rows={9}
              required
              placeholder="Paste copied Bradley County PDF text containing Offender's Name:, Booking #:, CURRENT CHARGES, etc."
              className="w-full rounded-xl border p-3 text-xs font-mono-tabular bg-transparent"
              style={{ borderColor: 'var(--line)', color: 'var(--txt)' }}
            />
            <div className="flex justify-end gap-2">
              <button
                type="button"
                onClick={() => setImportOpen(false)}
                className="min-h-[40px] px-4 rounded-xl border text-xs cursor-pointer"
                style={{ borderColor: 'var(--line)', color: 'var(--dim)' }}
              >
                Cancel
              </button>
              <button
                type="submit"
                className="min-h-[40px] px-5 rounded-xl text-xs font-bold cursor-pointer"
                style={{ backgroundColor: 'var(--accent)', color: 'var(--on-accent)' }}
              >
                Parse &amp; Save
              </button>
            </div>
          </form>
        </div>
      )}

      {/* Detail Modal */}
      {detailRecord && (
        <div className="fixed inset-0 z-50 flex items-center justify-center p-4 bg-black/75 backdrop-blur-sm">
          <div
            className="w-full max-w-lg max-h-[88vh] overflow-y-auto rounded-2xl border p-5 space-y-4"
            style={{ backgroundColor: 'var(--bg2)', borderColor: 'var(--line)' }}
          >
            <div className="flex items-start justify-between gap-3">
              <div>
                <h2 className="font-display font-bold text-xl" style={{ color: 'var(--txt)' }}>{detailRecord.name}</h2>
                <p className="text-xs font-mono-tabular" style={{ color: 'var(--dim2)' }}>
                  Booking #{detailRecord.bookingNumber || 'N/A'} · {detailRecord.bookDateTime || detailRecord.dateKey}
                </p>
              </div>
              <button type="button" onClick={() => setDetailRecord(null)} className="cursor-pointer" style={{ color: 'var(--dim)' }}>
                <X className="w-5 h-5" />
              </button>
            </div>

            {detailRecord.imageUrl && (
              <img
                src={detailRecord.imageUrl}
                alt={detailRecord.name}
                referrerPolicy="no-referrer"
                onClick={() => setZoomUrl(detailRecord.imageUrl ?? null)}
                className="w-full h-56 object-cover rounded-xl cursor-zoom-in"
              />
            )}

            <div className="rounded-xl p-3 font-bold font-mono-tabular text-sm" style={{ backgroundColor: 'var(--accent)', color: 'var(--on-accent)' }}>
              Bond: {detailRecord.bond || 'Not listed'}
            </div>

            <div className="grid grid-cols-2 gap-2 text-xs">
              {[
                ['Age', detailRecord.age],
                ['Sex / Race', `${detailRecord.sex || '—'} / ${detailRecord.race || '—'}`],
                ['Height / Weight', `${detailRecord.height || '—'} / ${detailRecord.weight || '—'}`],
                ['Hair / Eyes', `${detailRecord.hairColor || '—'} / ${detailRecord.eyeColor || '—'}`],
                ['Agency', detailRecord.arrestingAgency],
                ['Officer', detailRecord.arrestingOfficer],
              ].map(([k, v]) => (
                <div key={k} className="rounded-lg border p-2" style={{ borderColor: 'var(--line)', backgroundColor: 'var(--card2)' }}>
                  <p style={{ color: 'var(--dim2)' }}>{k}</p>
                  <p className="font-semibold mt-0.5" style={{ color: 'var(--txt)' }}>{v || '—'}</p>
                </div>
              ))}
            </div>

            <div className="space-y-1">
              <p className="text-xs font-bold" style={{ color: 'var(--accent)' }}>Charges</p>
              <p className="text-sm" style={{ color: 'var(--txt)' }}>{detailRecord.charges || 'None listed'}</p>
            </div>

            <div className="flex justify-end gap-2 pt-2">
              <button
                type="button"
                onClick={() => downloadShareCardPng(detailRecord, '#facc15')}
                className="min-h-[42px] px-4 rounded-xl text-xs font-bold flex items-center gap-1.5 cursor-pointer"
                style={{ backgroundColor: 'var(--accent2)', color: 'var(--on-accent)' }}
              >
                <Share2 className="w-4 h-4" /> Share Card PNG
              </button>
            </div>
          </div>
        </div>
      )}

      {/* Fullscreen Image Zoom */}
      {zoomUrl && (
        <div
          className="fixed inset-0 z-[60] bg-black/95 flex items-center justify-center p-4 cursor-zoom-out"
          onClick={() => setZoomUrl(null)}
        >
          <img src={zoomUrl} alt="Booking photo" referrerPolicy="no-referrer" className="max-w-full max-h-full rounded-xl" />
        </div>
      )}
    </div>
  );
};
