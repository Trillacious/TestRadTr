import React, { useMemo, useState } from 'react';
import {
  Edit3,
  Heart,
  Play,
  Plus,
  Radio,
  Search,
  Shuffle,
  Trash2,
} from 'lucide-react';
import type { FeedCategory, ScannerFeed } from '../types/models';

interface ChannelsScreenProps {
  feeds: ScannerFeed[];
  activeFeedId: string | null;
  isScanMode: boolean;
  onToggleScanMode: () => void;
  onSelectFeed: (feed: ScannerFeed) => void;
  onToggleFavorite: (feedId: string) => void;
  onDeleteFeed: (feedId: string) => void;
  onOpenAddFeed: () => void;
  onEditFeed: (feed: ScannerFeed) => void;
}

const CATEGORIES: Array<{ id: FeedCategory; label: string }> = [
  { id: 'ALL', label: 'All' },
  { id: 'HLS', label: 'HLS' },
  { id: 'POLICE', label: 'Police' },
  { id: 'FIRE_EMS', label: 'Fire / EMS' },
  { id: 'WEATHER', label: 'Weather' },
  { id: 'AVIATION', label: 'Aviation' },
  { id: 'RAIL_MARINE', label: 'Rail / Marine' },
  { id: 'AMATEUR', label: 'Ham / Tech' },
];

export const ChannelsScreen: React.FC<ChannelsScreenProps> = ({
  feeds,
  activeFeedId,
  isScanMode,
  onToggleScanMode,
  onSelectFeed,
  onToggleFavorite,
  onDeleteFeed,
  onOpenAddFeed,
  onEditFeed,
}) => {
  const [category, setCategory] = useState<FeedCategory>('ALL');
  const [query, setQuery] = useState('');
  const [favoritesOnly, setFavoritesOnly] = useState(false);

  const filtered = useMemo(() => {
    const q = query.trim().toLowerCase();
    return feeds.filter((f) => {
      if (favoritesOnly && !f.isFavorite) return false;
      if (category === 'HLS' && !f.isHls) return false;
      if (category !== 'ALL' && category !== 'HLS' && f.category !== category) return false;
      if (!q) return true;
      return `${f.name} ${f.tags} ${f.state} ${f.streamUrl}`.toLowerCase().includes(q);
    });
  }, [feeds, category, query, favoritesOnly]);

  return (
    <div className="max-w-6xl mx-auto px-3 sm:px-6 py-4 space-y-5">
      <header className="flex flex-wrap items-center justify-between gap-3">
        <div>
          <h1 className="font-display font-bold text-2xl" style={{ color: 'var(--txt)' }}>
            Radio Channels
          </h1>
          <p className="text-xs sm:text-sm" style={{ color: 'var(--dim2)' }}>
            {feeds.length} configured stream{feeds.length === 1 ? '' : 's'}
          </p>
        </div>

        <div className="flex items-center gap-2">
          <button
            type="button"
            onClick={onToggleScanMode}
            disabled={feeds.length < 2}
            className="min-h-[42px] px-3.5 rounded-xl text-xs font-semibold border flex items-center gap-1.5 cursor-pointer disabled:opacity-40 whitespace-nowrap"
            style={{
              borderColor: isScanMode ? 'var(--accent2)' : 'var(--line)',
              backgroundColor: isScanMode ? 'color-mix(in srgb, var(--accent2) 16%, transparent)' : 'transparent',
              color: isScanMode ? 'var(--accent2)' : 'var(--txt)',
            }}
          >
            <Shuffle className="w-4 h-4" />
            {isScanMode ? 'Scanning' : 'Scan Mode'}
          </button>
          <button
            type="button"
            onClick={onOpenAddFeed}
            className="min-h-[42px] px-4 rounded-xl text-xs font-bold flex items-center gap-1.5 cursor-pointer whitespace-nowrap"
            style={{ backgroundColor: 'var(--accent)', color: 'var(--on-accent)' }}
          >
            <Plus className="w-4 h-4" /> Add Stream
          </button>
        </div>
      </header>

      {/* Search + Favorites */}
      <div className="flex flex-col sm:flex-row gap-2">
        <label className="relative flex-1">
          <Search className="w-4 h-4 absolute left-3.5 top-1/2 -translate-y-1/2" style={{ color: 'var(--dim2)' }} />
          <input
            type="search"
            value={query}
            onChange={(e) => setQuery(e.target.value)}
            placeholder="Search channels by name, tags, or URL..."
            className="w-full min-h-[44px] rounded-xl border pl-10 pr-3 text-sm bg-transparent"
            style={{ borderColor: 'var(--line)', color: 'var(--txt)', backgroundColor: 'var(--card)' }}
          />
        </label>
        <button
          type="button"
          onClick={() => setFavoritesOnly(!favoritesOnly)}
          className="min-h-[44px] px-4 rounded-xl border text-xs font-semibold flex items-center justify-center gap-1.5 cursor-pointer whitespace-nowrap"
          style={{
            borderColor: favoritesOnly ? 'var(--danger)' : 'var(--line)',
            backgroundColor: favoritesOnly ? 'color-mix(in srgb, var(--danger) 15%, transparent)' : 'var(--card)',
            color: favoritesOnly ? 'var(--danger)' : 'var(--dim)',
          }}
        >
          <Heart className="w-4 h-4" fill={favoritesOnly ? 'currentColor' : 'none'} />
          Favorites
        </button>
      </div>

      {/* Category Filter Tabs */}
      <div className="flex gap-2 overflow-x-auto pb-1">
        {CATEGORIES.map((c) => {
          const active = category === c.id;
          return (
            <button
              key={c.id}
              type="button"
              onClick={() => setCategory(c.id)}
              className="min-h-[38px] px-3.5 rounded-xl text-xs font-semibold border cursor-pointer whitespace-nowrap shrink-0"
              style={{
                backgroundColor: active ? 'var(--accent)' : 'var(--card)',
                color: active ? 'var(--on-accent)' : 'var(--dim)',
                borderColor: active ? 'var(--accent)' : 'var(--line)',
              }}
            >
              {c.label}
            </button>
          );
        })}
      </div>

      {/* Feed Cards */}
      {filtered.length === 0 ? (
        <div
          className="rounded-2xl border border-dashed p-10 text-center space-y-3"
          style={{ backgroundColor: 'var(--card)', borderColor: 'var(--line)' }}
        >
          <Radio className="w-10 h-10 mx-auto" style={{ color: 'var(--dim2)' }} />
          <div className="space-y-1">
            <p className="font-display font-bold text-base" style={{ color: 'var(--txt)' }}>
              {feeds.length === 0 ? 'No streams configured' : 'No matching channels'}
            </p>
            <p className="text-xs max-w-md mx-auto" style={{ color: 'var(--dim2)' }}>
              {feeds.length === 0
                ? 'Fresh installs start blank. Add your authorized HLS (.m3u8) or public audio stream URL to start listening.'
                : 'Try adjusting your search or category filter.'}
            </p>
          </div>
          {feeds.length === 0 && (
            <button
              type="button"
              onClick={onOpenAddFeed}
              className="min-h-[44px] px-5 rounded-xl text-sm font-bold inline-flex items-center gap-2 cursor-pointer"
              style={{ backgroundColor: 'var(--accent)', color: 'var(--on-accent)' }}
            >
              <Plus className="w-4 h-4" /> Add HLS Stream
            </button>
          )}
        </div>
      ) : (
        <div className="grid grid-cols-1 md:grid-cols-2 gap-3">
          {filtered.map((feed) => {
            const active = feed.id === activeFeedId;
            return (
              <article
                key={feed.id}
                className="rounded-2xl border p-4 flex flex-col justify-between gap-3"
                style={{
                  backgroundColor: 'var(--card)',
                  borderColor: active ? 'var(--accent2)' : 'var(--line)',
                }}
              >
                <div className="flex items-start justify-between gap-3">
                  <div className="min-w-0">
                    <div className="flex items-center gap-2 text-[11px] font-mono-tabular">
                      <span className="font-bold" style={{ color: active ? 'var(--accent2)' : 'var(--accent)' }}>
                        {feed.category}
                      </span>
                      {feed.isHls && <span style={{ color: 'var(--dim2)' }}>· HLS</span>}
                      {feed.state && <span style={{ color: 'var(--dim2)' }}>· {feed.state}</span>}
                    </div>
                    <h2 className="font-display font-bold text-base truncate mt-0.5" style={{ color: 'var(--txt)' }}>
                      {feed.name}
                    </h2>
                    <p className="text-xs truncate mt-0.5 font-mono-tabular" style={{ color: 'var(--dim2)' }}>
                      {feed.streamUrl}
                    </p>
                  </div>
                  <button
                    type="button"
                    onClick={() => onToggleFavorite(feed.id)}
                    aria-label={feed.isFavorite ? 'Remove favorite' : 'Favorite channel'}
                    className="min-h-[38px] min-w-[38px] rounded-xl border flex items-center justify-center cursor-pointer shrink-0"
                    style={{
                      borderColor: feed.isFavorite ? 'var(--danger)' : 'var(--line)',
                      color: feed.isFavorite ? 'var(--danger)' : 'var(--dim2)',
                    }}
                  >
                    <Heart className="w-4 h-4" fill={feed.isFavorite ? 'currentColor' : 'none'} />
                  </button>
                </div>

                <div className="flex items-center justify-between gap-2 pt-2 border-t" style={{ borderColor: 'var(--line)' }}>
                  <button
                    type="button"
                    onClick={() => onSelectFeed(feed)}
                    className="min-h-[38px] px-4 rounded-xl text-xs font-bold flex items-center gap-1.5 cursor-pointer"
                    style={{
                      backgroundColor: active ? 'var(--accent2)' : 'var(--accent)',
                      color: 'var(--on-accent)',
                    }}
                  >
                    <Play className="w-3.5 h-3.5" /> {active ? 'Active' : 'Tune'}
                  </button>
                  <div className="flex items-center gap-1.5">
                    <button
                      type="button"
                      onClick={() => onEditFeed(feed)}
                      aria-label={`Edit ${feed.name}`}
                      className="min-h-[38px] min-w-[38px] rounded-xl border flex items-center justify-center cursor-pointer"
                      style={{ borderColor: 'var(--line)', color: 'var(--dim)' }}
                    >
                      <Edit3 className="w-4 h-4" />
                    </button>
                    <button
                      type="button"
                      onClick={() => onDeleteFeed(feed.id)}
                      aria-label={`Delete ${feed.name}`}
                      className="min-h-[38px] min-w-[38px] rounded-xl border flex items-center justify-center cursor-pointer"
                      style={{ borderColor: 'var(--line)', color: 'var(--danger)' }}
                    >
                      <Trash2 className="w-4 h-4" />
                    </button>
                  </div>
                </div>
              </article>
            );
          })}
        </div>
      )}
    </div>
  );
};
