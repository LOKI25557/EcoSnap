import React, { useState, useCallback } from 'react';
import {
  View,
  Text,
  StyleSheet,
  ScrollView,
  TouchableOpacity,
  RefreshControl,
  SafeAreaView,
} from 'react-native';
import { useNavigation, useFocusEffect } from '@react-navigation/native';
import { Ionicons } from '@expo/vector-icons';
import { useAuth } from '../context/AuthContext';
import { useApp } from '../context/AppContext';
import { detectionHistoryService, HistoryItem } from '../services/history/DetectionHistoryService';
import { ecoPointsService } from '../services/points/EcoPointsService';
import { environmentalImpactService } from '../services/dashboard/EnvironmentalImpactService';
import Card from '../components/Card';

interface WasteCategoryMeta {
  name: string;
  iconName: keyof typeof Ionicons.glyphMap;
  color: string;
  text: string;
  tip: string;
}

const WASTE_CATEGORIES: WasteCategoryMeta[] = [
  { name: 'Plastic', iconName: 'water-outline', color: '#E3F2FD', text: '#1565C0', tip: 'Rinse & dry bottles' },
  { name: 'Paper', iconName: 'document-text-outline', color: '#FFF8E1', text: '#F57F17', tip: 'Keep dry, flatten' },
  { name: 'Glass', iconName: 'wine-outline', color: '#E8F5E9', text: '#2E7D32', tip: 'Remove caps, rinse' },
  { name: 'Metal', iconName: 'construct-outline', color: '#ECEFF1', text: '#37474F', tip: 'Crush soda cans' },
  { name: 'Cardboard', iconName: 'cube-outline', color: '#EFEBE9', text: '#4E342E', tip: 'Remove tape, flatten' },
  { name: 'Organic', iconName: 'leaf-outline', color: '#F1F8E9', text: '#33691E', tip: 'Ideal for compost' },
  { name: 'Battery', iconName: 'battery-charging-outline', color: '#FFEBEE', text: '#C62828', tip: 'Hazardous drop-off' },
  { name: 'E-waste', iconName: 'laptop-outline', color: '#EDE7F6', text: '#4527A0', tip: 'Drop at e-waste hubs' },
];

const HomeScreen = () => {
  const navigation = useNavigation<any>();
  const { user } = useAuth();
  const {
    recentScans: appScans,
    totalPoints: appPoints,
    totalScans: appTotalScans,
    co2DivertedKg: appCo2,
    streakDays: appStreak,
  } = useApp();

  const [historyScans, setHistoryScans] = useState<HistoryItem[]>([]);
  const [totalScansCount, setTotalScansCount] = useState(appTotalScans || 3);
  const [points, setPoints] = useState(appPoints || 175);
  const [co2Saved, setCo2Saved] = useState(appCo2 ? appCo2.toFixed(1) : '0.5');
  const [refreshing, setRefreshing] = useState(false);

  const loadHomeData = async () => {
    try {
      const history = await detectionHistoryService.getHistory();
      if (history && history.length > 0) {
        setHistoryScans(history.slice(0, 4));
        setTotalScansCount(Math.max(history.length, appTotalScans));
        const impact = environmentalImpactService.getComprehensiveImpact(history);
        if (impact) {
          setCo2Saved(impact.co2SavedKg.toFixed(1));
        }
      }

      const pointsData = await ecoPointsService.getPoints();
      if (pointsData && pointsData.totalPoints > 0) {
        setPoints(pointsData.totalPoints);
      }
    } catch (error) {
      console.error('Error loading home data:', error);
    }
  };

  useFocusEffect(
    useCallback(() => {
      loadHomeData();
    }, [appTotalScans, appPoints, appCo2])
  );

  const onRefresh = async () => {
    setRefreshing(true);
    await loadHomeData();
    setRefreshing(false);
  };

  return (
    <SafeAreaView style={styles.safeArea}>
      <ScrollView
        style={styles.container}
        contentContainerStyle={styles.contentContainer}
        refreshControl={<RefreshControl refreshing={refreshing} onRefresh={onRefresh} />}
      >
        {/* Header Greeting */}
        <View style={styles.header}>
          <View>
            <Text style={styles.greeting}>Welcome Back</Text>
            <Text style={styles.userName}>{user?.displayName || 'Eco Explorer'}</Text>
          </View>
          <View style={styles.pointsBadge}>
            <Ionicons name="flash" size={15} color="#F57F17" style={{ marginRight: 4 }} />
            <Text style={styles.pointsText}>{points} pts</Text>
          </View>
        </View>

        {/* Hero AI Camera Card */}
        <TouchableOpacity
          style={styles.heroCard}
          activeOpacity={0.88}
          onPress={() => navigation.navigate('Camera')}
        >
          <View style={styles.heroContent}>
            <View style={styles.heroBadge}>
              <Text style={styles.heroBadgeText}>AI POWERED • TFLITE</Text>
            </View>
            <Text style={styles.heroTitle}>Snap & Identify Waste</Text>
            <Text style={styles.heroSubtitle}>
              Point your camera at any waste item for instant on-device segregation guidance.
            </Text>
            <View style={styles.heroButton}>
              <Ionicons name="camera" size={16} color="#2E7D32" style={{ marginRight: 6 }} />
              <Text style={styles.heroButtonText}>Open Scanner</Text>
            </View>
          </View>
        </TouchableOpacity>

        {/* Quick Stats Grid */}
        <View style={styles.statsGrid}>
          <View style={styles.statCard}>
            <View style={[styles.statIconBox, { backgroundColor: '#E8F5E9' }]}>
              <Ionicons name="scan-outline" size={20} color="#2E7D32" />
            </View>
            <Text style={styles.statValue}>{totalScansCount}</Text>
            <Text style={styles.statLabel}>Scans Recorded</Text>
          </View>
          <View style={styles.statCard}>
            <View style={[styles.statIconBox, { backgroundColor: '#E3F2FD' }]}>
              <Ionicons name="leaf-outline" size={20} color="#1565C0" />
            </View>
            <Text style={styles.statValue}>{co2Saved} kg</Text>
            <Text style={styles.statLabel}>CO₂ Diverted</Text>
          </View>
          <View style={styles.statCard}>
            <View style={[styles.statIconBox, { backgroundColor: '#E0F2F1' }]}>
              <Ionicons name="location-outline" size={20} color="#00796B" />
            </View>
            <Text style={styles.statValue}>Nearby</Text>
            <Text style={styles.statLabel}>Centers</Text>
          </View>
          <View style={styles.statCard}>
            <View style={[styles.statIconBox, { backgroundColor: '#FBE9E7' }]}>
              <Ionicons name="flame-outline" size={20} color="#D84315" />
            </View>
            <Text style={styles.statValue}>{appStreak} Days</Text>
            <Text style={styles.statLabel}>Eco Streak</Text>
          </View>
        </View>

        {/* Quick Navigation Rows */}
        <View style={styles.quickNavSection}>
          <Text style={styles.sectionTitle}>Explore EcoSnap</Text>

          <TouchableOpacity
            style={styles.navRow}
            activeOpacity={0.7}
            onPress={() => navigation.navigate('Map')}
          >
            <View style={[styles.navIconBox, { backgroundColor: '#E8F5E9' }]}>
              <Ionicons name="map-outline" size={22} color="#2E7D32" />
            </View>
            <View style={styles.navTextBox}>
              <Text style={styles.navTitle}>Find Recycling Centers</Text>
              <Text style={styles.navDesc}>Explore verified drop-off hubs around your location</Text>
            </View>
            <Ionicons name="chevron-forward" size={18} color="#9E9E9E" />
          </TouchableOpacity>

          <TouchableOpacity
            style={styles.navRow}
            activeOpacity={0.7}
            onPress={() => navigation.navigate('Analytics')}
          >
            <View style={[styles.navIconBox, { backgroundColor: '#EDE7F6' }]}>
              <Ionicons name="stats-chart-outline" size={22} color="#6A1B9A" />
            </View>
            <View style={styles.navTextBox}>
              <Text style={styles.navTitle}>Sustainability Dashboard</Text>
              <Text style={styles.navDesc}>View carbon footprint trends, badges & goals</Text>
            </View>
            <Ionicons name="chevron-forward" size={18} color="#9E9E9E" />
          </TouchableOpacity>
        </View>

        {/* Waste Categories Reference */}
        <View style={styles.section}>
          <Text style={styles.sectionTitle}>Segregation Guide (8 Classes)</Text>
          <Text style={styles.sectionSubtitle}>Tap the camera to classify any of these materials</Text>
          <ScrollView
            horizontal
            showsHorizontalScrollIndicator={false}
            contentContainerStyle={styles.categoriesScroll}
          >
            {WASTE_CATEGORIES.map((item) => (
              <View key={item.name} style={[styles.categoryCard, { backgroundColor: item.color }]}>
                <View style={styles.categoryIconCircle}>
                  <Ionicons name={item.iconName} size={24} color={item.text} />
                </View>
                <Text style={[styles.categoryName, { color: item.text }]}>{item.name}</Text>
                <Text style={styles.categoryTip}>{item.tip}</Text>
              </View>
            ))}
          </ScrollView>
        </View>

        {/* Recent AI Scans Section */}
        <View style={styles.section}>
          <View style={styles.sectionHeaderRow}>
            <Text style={styles.sectionTitle}>Recent AI Scans</Text>
            <TouchableOpacity onPress={() => navigation.navigate('Analytics')}>
              <Text style={styles.seeAllText}>View All</Text>
            </TouchableOpacity>
          </View>

          {/* Render real stored scans */}
          {historyScans.length > 0 ? (
            historyScans.map((scan) => (
              <Card key={scan.id} style={styles.scanItemCard}>
                <View style={styles.scanRow}>
                  <View style={[styles.scanIconCircle, { backgroundColor: '#E8F5E9' }]}>
                    <Ionicons name="scan" size={20} color="#2E7D32" />
                  </View>
                  <View style={styles.scanInfo}>
                    <Text style={styles.scanCategory}>
                      {scan.response?.result?.primaryCategory || 'Recyclable'}
                    </Text>
                    <Text style={styles.scanDate}>
                      {new Date(scan.timestamp).toLocaleDateString()} at{' '}
                      {new Date(scan.timestamp).toLocaleTimeString([], { hour: '2-digit', minute: '2-digit' })}
                    </Text>
                  </View>
                  <View style={styles.confidenceBadge}>
                    <Text style={styles.confidenceText}>
                      {((scan.response?.result?.confidence || 0) * 100).toFixed(0)}%
                    </Text>
                  </View>
                </View>
              </Card>
            ))
          ) : (
            appScans.slice(0, 4).map((scan) => (
              <Card key={scan.id} style={styles.scanItemCard}>
                <View style={styles.scanRow}>
                  <View style={[styles.scanIconCircle, { backgroundColor: '#E8F5E9' }]}>
                    <Ionicons name="cube-outline" size={20} color="#2E7D32" />
                  </View>
                  <View style={styles.scanInfo}>
                    <Text style={styles.scanCategory}>{scan.category}</Text>
                    <Text style={styles.scanDate}>
                      {new Date(scan.detectedAt).toLocaleDateString()} • {scan.pointsAwarded || 25} pts
                    </Text>
                  </View>
                  <View style={styles.confidenceBadge}>
                    <Text style={styles.confidenceText}>
                      {((scan.confidenceScore || 0.9) * 100).toFixed(0)}%
                    </Text>
                  </View>
                </View>
              </Card>
            ))
          )}
        </View>

        <View style={{ height: 32 }} />
      </ScrollView>
    </SafeAreaView>
  );
};

const styles = StyleSheet.create({
  safeArea: {
    flex: 1,
    backgroundColor: '#F7F9F6',
  },
  container: {
    flex: 1,
  },
  contentContainer: {
    padding: 16,
    gap: 16,
  },
  header: {
    flexDirection: 'row',
    justifyContent: 'space-between',
    alignItems: 'center',
    marginBottom: 4,
  },
  greeting: {
    fontSize: 14,
    color: '#666',
    fontWeight: '500',
  },
  userName: {
    fontSize: 22,
    fontWeight: '700',
    color: '#1B3B22',
  },
  pointsBadge: {
    flexDirection: 'row',
    alignItems: 'center',
    backgroundColor: '#FFF8E1',
    paddingHorizontal: 12,
    paddingVertical: 6,
    borderRadius: 20,
    borderWidth: 1,
    borderColor: '#FFE082',
  },
  pointsText: {
    fontSize: 14,
    fontWeight: '700',
    color: '#F57F17',
  },
  heroCard: {
    backgroundColor: '#2E7D32',
    borderRadius: 16,
    padding: 20,
    shadowColor: '#1B5E20',
    shadowOffset: { width: 0, height: 4 },
    shadowOpacity: 0.2,
    shadowRadius: 8,
    elevation: 4,
  },
  heroContent: {
    gap: 8,
  },
  heroBadge: {
    alignSelf: 'flex-start',
    backgroundColor: 'rgba(255, 255, 255, 0.22)',
    paddingHorizontal: 10,
    paddingVertical: 4,
    borderRadius: 12,
  },
  heroBadgeText: {
    color: '#FFFFFF',
    fontSize: 11,
    fontWeight: '700',
    letterSpacing: 0.8,
  },
  heroTitle: {
    fontSize: 22,
    fontWeight: '700',
    color: '#FFFFFF',
  },
  heroSubtitle: {
    fontSize: 13,
    color: '#E8F5E9',
    lineHeight: 18,
  },
  heroButton: {
    flexDirection: 'row',
    alignItems: 'center',
    alignSelf: 'flex-start',
    backgroundColor: '#FFFFFF',
    paddingHorizontal: 16,
    paddingVertical: 9,
    borderRadius: 20,
    marginTop: 6,
  },
  heroButtonText: {
    color: '#2E7D32',
    fontWeight: '700',
    fontSize: 13,
  },
  statsGrid: {
    flexDirection: 'row',
    gap: 10,
  },
  statCard: {
    flex: 1,
    backgroundColor: '#FFFFFF',
    borderRadius: 12,
    padding: 12,
    alignItems: 'center',
    elevation: 2,
    shadowColor: '#000',
    shadowOffset: { width: 0, height: 1 },
    shadowOpacity: 0.08,
    shadowRadius: 3,
  },
  statIconBox: {
    width: 36,
    height: 36,
    borderRadius: 18,
    justifyContent: 'center',
    alignItems: 'center',
    marginBottom: 6,
  },
  statValue: {
    fontSize: 14,
    fontWeight: '700',
    color: '#1B3B22',
  },
  statLabel: {
    fontSize: 10,
    color: '#757575',
    marginTop: 2,
    textAlign: 'center',
  },
  quickNavSection: {
    backgroundColor: '#FFFFFF',
    borderRadius: 14,
    padding: 16,
    elevation: 2,
    shadowColor: '#000',
    shadowOffset: { width: 0, height: 1 },
    shadowOpacity: 0.08,
    shadowRadius: 3,
    gap: 12,
  },
  navRow: {
    flexDirection: 'row',
    alignItems: 'center',
    paddingVertical: 6,
  },
  navIconBox: {
    width: 44,
    height: 44,
    borderRadius: 10,
    justifyContent: 'center',
    alignItems: 'center',
    marginRight: 14,
  },
  navTextBox: {
    flex: 1,
  },
  navTitle: {
    fontSize: 14,
    fontWeight: '600',
    color: '#212121',
  },
  navDesc: {
    fontSize: 12,
    color: '#757575',
    marginTop: 2,
  },
  section: {
    gap: 8,
  },
  sectionTitle: {
    fontSize: 17,
    fontWeight: '700',
    color: '#1B3B22',
  },
  sectionSubtitle: {
    fontSize: 12,
    color: '#757575',
  },
  sectionHeaderRow: {
    flexDirection: 'row',
    justifyContent: 'space-between',
    alignItems: 'center',
  },
  seeAllText: {
    fontSize: 13,
    color: '#2E7D32',
    fontWeight: '600',
  },
  categoriesScroll: {
    gap: 10,
    paddingVertical: 4,
  },
  categoryCard: {
    width: 130,
    borderRadius: 12,
    padding: 12,
    alignItems: 'center',
  },
  categoryIconCircle: {
    width: 44,
    height: 44,
    borderRadius: 22,
    backgroundColor: 'rgba(255,255,255,0.7)',
    justifyContent: 'center',
    alignItems: 'center',
    marginBottom: 8,
  },
  categoryName: {
    fontSize: 13,
    fontWeight: '700',
    marginBottom: 4,
  },
  categoryTip: {
    fontSize: 10,
    color: '#616161',
    textAlign: 'center',
  },
  scanItemCard: {
    padding: 14,
    marginBottom: 8,
  },
  scanRow: {
    flexDirection: 'row',
    alignItems: 'center',
  },
  scanIconCircle: {
    width: 38,
    height: 38,
    borderRadius: 19,
    justifyContent: 'center',
    alignItems: 'center',
    marginRight: 12,
  },
  scanInfo: {
    flex: 1,
  },
  scanCategory: {
    fontSize: 15,
    fontWeight: '600',
    color: '#212121',
  },
  scanDate: {
    fontSize: 12,
    color: '#757575',
    marginTop: 2,
  },
  confidenceBadge: {
    backgroundColor: '#E8F5E9',
    paddingHorizontal: 10,
    paddingVertical: 5,
    borderRadius: 8,
  },
  confidenceText: {
    fontSize: 12,
    fontWeight: '700',
    color: '#2E7D32',
  },
});

export default HomeScreen;
