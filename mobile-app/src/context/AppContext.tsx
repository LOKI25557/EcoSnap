import React, { createContext, useMemo, useState, useEffect, ReactNode } from 'react';
import AsyncStorage from '@react-native-async-storage/async-storage';
import { WasteItem } from '../types/WasteItem';
import { WasteCategory } from '../constants/wasteCategories';
import { ecoPointsService } from '../services/points/EcoPointsService';

const SCANS_STORAGE_KEY = '@ecosnap_recent_scans';
const STATS_STORAGE_KEY = '@ecosnap_user_stats';

const SEED_SCANS: WasteItem[] = [
  {
    id: 'seed-1',
    userId: 'lokesh',
    category: WasteCategory.PLASTIC,
    confidenceScore: 0.94,
    detectedAt: new Date(Date.now() - 1000 * 60 * 18),
    pointsAwarded: 25,
  },
  {
    id: 'seed-2',
    userId: 'lokesh',
    category: WasteCategory.PAPER,
    confidenceScore: 0.91,
    detectedAt: new Date(Date.now() - 1000 * 60 * 75),
    pointsAwarded: 20,
  },
  {
    id: 'seed-3',
    userId: 'lokesh',
    category: WasteCategory.METAL,
    confidenceScore: 0.96,
    detectedAt: new Date(Date.now() - 1000 * 60 * 180),
    pointsAwarded: 30,
  },
];

interface AppContextType {
  theme: 'light' | 'dark';
  setTheme: (theme: 'light' | 'dark') => void;
  recentScans: WasteItem[];
  latestScan: WasteItem | null;
  totalPoints: number;
  totalScans: number;
  co2DivertedKg: number;
  streakDays: number;
  addScan: (scan: WasteItem) => void;
  clearScans: () => void;
}

export const AppContext = createContext<AppContextType>({
  theme: 'light',
  setTheme: () => {},
  recentScans: [],
  latestScan: null,
  totalPoints: 175,
  totalScans: 3,
  co2DivertedKg: 0.45,
  streakDays: 4,
  addScan: () => {},
  clearScans: () => {},
});

export const AppProvider: React.FC<{ children: ReactNode }> = ({ children }) => {
  const [theme, setTheme] = useState<'light' | 'dark'>('light');
  const [recentScans, setRecentScans] = useState<WasteItem[]>(SEED_SCANS);
  const [totalPoints, setTotalPoints] = useState(175);
  const [streakDays, setStreakDays] = useState(4);
  const [co2DivertedKg, setCo2DivertedKg] = useState(0.45);

  // Load persisted scans and stats on app launch
  useEffect(() => {
    const loadStoredData = async () => {
      try {
        const storedScansJson = await AsyncStorage.getItem(SCANS_STORAGE_KEY);
        if (storedScansJson) {
          const parsed = JSON.parse(storedScansJson);
          if (Array.isArray(parsed) && parsed.length > 0) {
            const mappedScans = parsed.map((item: any) => ({
              ...item,
              detectedAt: item.detectedAt ? new Date(item.detectedAt) : new Date(),
            }));
            setRecentScans(mappedScans);
          }
        } else {
          // Store initial seed
          await AsyncStorage.setItem(SCANS_STORAGE_KEY, JSON.stringify(SEED_SCANS));
        }

        const storedStatsJson = await AsyncStorage.getItem(STATS_STORAGE_KEY);
        if (storedStatsJson) {
          const stats = JSON.parse(storedStatsJson);
          if (stats.totalPoints) setTotalPoints(stats.totalPoints);
          if (stats.streakDays) setStreakDays(stats.streakDays);
          if (stats.co2DivertedKg) setCo2DivertedKg(stats.co2DivertedKg);
        }
      } catch (err) {
        console.warn('Failed to load local storage scans:', err);
      }
    };

    loadStoredData();
  }, []);

  const addScan = (scan: WasteItem) => {
    setRecentScans(current => {
      const updated = [scan, ...current].slice(0, 50);
      AsyncStorage.setItem(SCANS_STORAGE_KEY, JSON.stringify(updated)).catch(e =>
        console.warn('Failed to persist scan:', e)
      );
      return updated;
    });

    const pts = scan.pointsAwarded || 25;
    const addedCo2 = 0.08; // average 80g CO2 saved per diverted item

    setTotalPoints(prev => {
      const nextPts = prev + pts;
      setCo2DivertedKg(prevCo2 => {
        const nextCo2 = parseFloat((prevCo2 + addedCo2).toFixed(2));
        AsyncStorage.setItem(
          STATS_STORAGE_KEY,
          JSON.stringify({ totalPoints: nextPts, streakDays, co2DivertedKg: nextCo2 })
        ).catch(() => {});
        return nextCo2;
      });
      return nextPts;
    });

    // Also update EcoPoints service for analytics compatibility
    ecoPointsService.addPoints({
      id: `pt-${Date.now()}`,
      source: 'scan',
      points: pts,
      description: `Scanned ${scan.category}`,
      timestamp: Date.now(),
    }).catch(() => {});
  };

  const clearScans = () => {
    setRecentScans([]);
    AsyncStorage.removeItem(SCANS_STORAGE_KEY).catch(() => {});
  };

  const value = useMemo<AppContextType>(
    () => ({
      theme,
      setTheme,
      recentScans,
      latestScan: recentScans[0] ?? null,
      totalPoints,
      totalScans: recentScans.length,
      co2DivertedKg,
      streakDays,
      addScan,
      clearScans,
    }),
    [theme, recentScans, totalPoints, co2DivertedKg, streakDays]
  );

  return <AppContext.Provider value={value}>{children}</AppContext.Provider>;
};

export const useApp = () => React.useContext(AppContext);
