import React, { useState } from 'react';
import { Bell, Download, Edit3, FileAudio, Trash2 } from 'lucide-react';
import type { RadioRecording, TriggerAlertEvent } from '../types/models';

interface ClipsScreenProps {
  recordings: RadioRecording[];
  alertHistory: TriggerAlertEvent[];
  onRenameRecording: (id: string, newTitle: string) => void;
  onDeleteRecording: (id: string) => void;
  onClearAlertHistory: () => void;
}

function formatDuration(ms: number): string {
  const s = Math.max(0, Math.round(ms / 1000));
  const m = Math.floor(s / 60);
  const rem = s % 60;
  return `${m}:${String(rem).padStart(2, '0')}`;
}

export const ClipsScreen: React.FC<ClipsScreenProps> = ({
  recordings,
  alertHistory,
  onRenameRecording,
  onDeleteRecording,
  onClearAlertHistory,
}) => {
  const [editingId, setEditingId] = useState<string | null>(null);
  const [titleDraft, setTitleDraft] = useState('');

  return (
    <div className="max-w-5xl mx-auto px-3 sm:px-6 py-4 space-y-6">
      <header>
        <h1 className="font-display font-bold text-2xl" style={{ color: 'var(--txt)' }}>
          Saved Clips &amp; Alert History
        </h1>
        <p className="text-xs sm:text-sm" style={{ color: 'var(--dim2)' }}>
          Recorded radio audio snippets and matched keyword trigger events
        </p>
      </header>

      {/* Clips */}
      <section className="space-y-3">
        <h2 className="font-display font-bold text-base flex items-center gap-2" style={{ color: 'var(--txt)' }}>
          <FileAudio className="w-4 h-4" style={{ color: 'var(--accent)' }} />
          Recordings ({recordings.length})
        </h2>

        {recordings.length === 0 ? (
          <div className="rounded-2xl border border-dashed p-8 text-center text-sm" style={{ backgroundColor: 'var(--card)', borderColor: 'var(--line)', color: 'var(--dim2)' }}>
            No saved clips yet. Use Record or Save Clip on the Console tab to store audio snippets.
          </div>
        ) : (
          <div className="space-y-3">
            {recordings.map((rec) => {
              const isEditing = editingId === rec.id;
              return (
                <article
                  key={rec.id}
                  className="rounded-2xl border p-4 space-y-3"
                  style={{ backgroundColor: 'var(--card)', borderColor: 'var(--line)' }}
                >
                  <div className="flex flex-wrap items-start justify-between gap-2">
                    <div className="min-w-0 flex-1">
                      {isEditing ? (
                        <div className="flex gap-2">
                          <input
                            type="text"
                            value={titleDraft}
                            onChange={(e) => setTitleDraft(e.target.value)}
                            className="flex-1 min-h-[36px] rounded-lg border px-2.5 text-sm bg-transparent"
                            style={{ borderColor: 'var(--line)', color: 'var(--txt)' }}
                          />
                          <button
                            type="button"
                            onClick={() => {
                              if (titleDraft.trim()) onRenameRecording(rec.id, titleDraft.trim());
                              setEditingId(null);
                            }}
                            className="min-h-[36px] px-3 rounded-lg text-xs font-bold cursor-pointer"
                            style={{ backgroundColor: 'var(--accent)', color: 'var(--on-accent)' }}
                          >
                            Save
                          </button>
                        </div>
                      ) : (
                        <h3 className="font-display font-bold text-base truncate" style={{ color: 'var(--txt)' }}>
                          {rec.title}
                        </h3>
                      )}
                      <p className="text-xs font-mono-tabular mt-0.5" style={{ color: 'var(--dim2)' }}>
                        {rec.feedName} · {formatDuration(rec.durationMs)} ·{' '}
                        {new Date(rec.createdAtMs).toLocaleString([], { month: 'short', day: 'numeric', hour: '2-digit', minute: '2-digit' })}
                      </p>
                    </div>
                    <div className="flex items-center gap-1.5">
                      <button
                        type="button"
                        onClick={() => {
                          setEditingId(rec.id);
                          setTitleDraft(rec.title);
                        }}
                        aria-label="Rename clip"
                        className="min-h-[36px] min-w-[36px] rounded-lg border flex items-center justify-center cursor-pointer"
                        style={{ borderColor: 'var(--line)', color: 'var(--dim)' }}
                      >
                        <Edit3 className="w-4 h-4" />
                      </button>
                      {rec.audioUrl && (
                        <a
                          href={rec.audioUrl}
                          download={`${rec.title.replace(/\W+/g, '_')}.webm`}
                          aria-label="Download clip"
                          className="min-h-[36px] min-w-[36px] rounded-lg border flex items-center justify-center"
                          style={{ borderColor: 'var(--line)', color: 'var(--accent2)' }}
                        >
                          <Download className="w-4 h-4" />
                        </a>
                      )}
                      <button
                        type="button"
                        onClick={() => onDeleteRecording(rec.id)}
                        aria-label="Delete clip"
                        className="min-h-[36px] min-w-[36px] rounded-lg border flex items-center justify-center cursor-pointer"
                        style={{ borderColor: 'var(--line)', color: 'var(--danger)' }}
                      >
                        <Trash2 className="w-4 h-4" />
                      </button>
                    </div>
                  </div>

                  {rec.audioUrl ? (
                    <audio controls src={rec.audioUrl} className="w-full h-10" />
                  ) : (
                    <p className="text-xs italic" style={{ color: 'var(--dim2)' }}>
                      Audio buffer expired across browser reload; transcript note preserved below.
                    </p>
                  )}

                  {rec.transcriptText && (
                    <p className="text-sm" style={{ color: 'var(--txt)' }}>{rec.transcriptText}</p>
                  )}
                  {rec.breakdownSummary && (
                    <p className="text-xs border-l-2 pl-2.5" style={{ borderColor: 'var(--accent2)', color: 'var(--dim)' }}>
                      {rec.breakdownSummary}
                    </p>
                  )}
                </article>
              );
            })}
          </div>
        )}
      </section>

      {/* Alert History */}
      <section className="space-y-3">
        <div className="flex items-center justify-between gap-2">
          <h2 className="font-display font-bold text-base flex items-center gap-2" style={{ color: 'var(--txt)' }}>
            <Bell className="w-4 h-4" style={{ color: 'var(--warning)' }} />
            Trigger Alert History ({alertHistory.length})
          </h2>
          {alertHistory.length > 0 && (
            <button
              type="button"
              onClick={onClearAlertHistory}
              className="min-h-[34px] px-3 rounded-lg border text-xs cursor-pointer"
              style={{ borderColor: 'var(--line)', color: 'var(--dim)' }}
            >
              Clear History
            </button>
          )}
        </div>

        {alertHistory.length === 0 ? (
          <div className="rounded-2xl border border-dashed p-6 text-center text-sm" style={{ backgroundColor: 'var(--card)', borderColor: 'var(--line)', color: 'var(--dim2)' }}>
            No trigger alert hits recorded yet.
          </div>
        ) : (
          <div className="space-y-2">
            {alertHistory.map((ev) => (
              <div
                key={ev.id}
                className="rounded-xl border p-3.5 flex flex-wrap items-start justify-between gap-2"
                style={{ backgroundColor: 'var(--card)', borderColor: 'var(--line)' }}
              >
                <div className="min-w-0 space-y-0.5">
                  <p className="text-xs font-bold font-mono-tabular" style={{ color: 'var(--warning)' }}>
                    {ev.phrase} · {ev.intensity}
                  </p>
                  <p className="text-sm" style={{ color: 'var(--txt)' }}>{ev.transcriptExcerpt}</p>
                  <p className="text-[11px]" style={{ color: 'var(--dim2)' }}>{ev.feedName}</p>
                </div>
                <span className="text-xs font-mono-tabular shrink-0" style={{ color: 'var(--dim2)' }}>
                  {new Date(ev.timestampMs).toLocaleString([], { month: 'short', day: 'numeric', hour: '2-digit', minute: '2-digit' })}
                </span>
              </div>
            ))}
          </div>
        )}
      </section>
    </div>
  );
};
