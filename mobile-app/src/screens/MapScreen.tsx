import React, { useEffect, useState, useCallback, useMemo, useRef } from 'react';
import {
  View,
  StyleSheet,
  ActivityIndicator,
  Alert,
  Text,
  useColorScheme,
  Platform,
  Linking,
  TextInput,
  ScrollView,
  TouchableOpacity,
} from 'react-native';
import MapView from 'react-native-maps';
import { Ionicons } from '@expo/vector-icons';
import { LocationService } from '../services/location/LocationService';
import { facilityService } from '../services/recycling/facilityService';
import { mapsService } from '../services/location/mapsService';
import { Facility } from '../types/Facility';
import { FacilityMarker } from '../components/maps/FacilityMarker';
import { FacilityDetailsCard } from '../components/maps/FacilityDetailsCard';
import { LocationAnalyticsService } from '../services/location/LocationAnalyticsService';
import { Coordinate } from '../services/location/DistanceCalculator';
import { authService } from '../services/firebase/authService';
import { communityReportRepository } from '../services/firebase/communityReportRepository';
import { CommunityReport } from '../types/CommunityReport';
import { CommunityReportMarker } from '../components/maps/CommunityReportMarker';
import { CommunityReportDetailsCard } from '../components/maps/CommunityReportDetailsCard';

type FilterType = 'all' | 'recycling' | 'ewaste' | 'donation' | 'reports';

const MapScreen = () => {
  const isDarkMode = useColorScheme() === 'dark';
  const mapRef = useRef<MapView>(null);
  const [userLocation, setUserLocation] = useState<Coordinate | null>(null);
  const [facilities, setFacilities] = useState<Facility[]>([]);
  const [reports, setReports] = useState<CommunityReport[]>([]);
  const [selectedFacility, setSelectedFacility] = useState<Facility | null>(null);
  const [selectedReport, setSelectedReport] = useState<CommunityReport | null>(null);
  const [filter, setFilter] = useState<FilterType>('all');
  const [searchQuery, setSearchQuery] = useState('');
  const [loading, setLoading] = useState(true);

  const fetchFacilities = useCallback(async (location: Coordinate) => {
    try {
      const nearby = await facilityService.searchNearbyFacilities(location.latitude, location.longitude, 50000);
      setFacilities(nearby);
    } catch (error) {
      console.warn('Error fetching facilities, falling back:', error);
      try {
        const fallback = await facilityService.searchNearbyFacilities(12.9716, 77.5946, 50000);
        setFacilities(fallback);
      } catch (err) {
        console.error('Failed to load fallback facilities:', err);
      }
    }
  }, []);

  const fetchReports = useCallback(async () => {
    const user = authService.getCurrentUser();
    if (!user) return;

    try {
      const response = await communityReportRepository.list({ userId: user.uid });
      setReports(response.items);
    } catch (error) {
      console.error('Error fetching community reports:', error);
    }
  }, []);

  const loadData = useCallback(async () => {
    setLoading(true);
    await LocationService.requestLocationPermission();
    const location = await LocationService.getCurrentLocation();
    if (location) {
      setUserLocation(location);
      await Promise.all([fetchFacilities(location), fetchReports()]);
    } else {
      // Default fallback region (Bengaluru, India)
      const defaultLoc = { latitude: 12.9716, longitude: 77.5946 };
      setUserLocation(defaultLoc);
      await Promise.all([fetchFacilities(defaultLoc), fetchReports()]);
    }
    setLoading(false);
  }, [fetchFacilities, fetchReports]);

  useEffect(() => {
    loadData();
    return () => {
      LocationService.stopWatchingLocation();
    };
  }, [loadData]);

  // Memoized filtered facilities
  const filteredFacilities = useMemo(() => {
    let result = facilities;

    if (filter === 'recycling') {
      result = result.filter((f) => f.type === 'recycling_center');
    } else if (filter === 'ewaste') {
      result = result.filter((f) => f.type === 'ewaste_facility');
    } else if (filter === 'donation') {
      result = result.filter((f) => f.type === 'donation_center');
    } else if (filter === 'reports') {
      return [];
    }

    if (searchQuery.trim()) {
      const query = searchQuery.toLowerCase();
      result = result.filter(
        (f) =>
          f.name.toLowerCase().includes(query) ||
          f.address.toLowerCase().includes(query) ||
          (f.acceptedMaterials && f.acceptedMaterials.some((m) => m.toLowerCase().includes(query)))
      );
    }

    return result;
  }, [facilities, filter, searchQuery]);

  // Memoized filtered reports
  const filteredReports = useMemo(() => {
    if (filter !== 'all' && filter !== 'reports') {
      return [];
    }

    let result = reports;

    if (searchQuery.trim()) {
      const query = searchQuery.toLowerCase();
      result = result.filter(
        (r) =>
          r.description.toLowerCase().includes(query) ||
          (r.address && r.address.toLowerCase().includes(query)) ||
          r.type.toLowerCase().includes(query)
      );
    }

    return result;
  }, [reports, filter, searchQuery]);

  const handleFacilityPress = (facility: Facility) => {
    setSelectedReport(null);
    setSelectedFacility(facility);
    if (facility.distanceMeters !== undefined) {
      LocationAnalyticsService.trackVisit(facility.id, facility.distanceMeters / 1000);
    }
    if (mapRef.current && facility.latitude && facility.longitude) {
      mapRef.current.animateToRegion(
        {
          latitude: facility.latitude,
          longitude: facility.longitude,
          latitudeDelta: 0.02,
          longitudeDelta: 0.02,
        },
        500
      );
    }
  };

  const handleReportPress = (report: CommunityReport) => {
    setSelectedFacility(null);
    setSelectedReport(report);
  };

  const handleNavigate = async () => {
    if (selectedFacility) {
      LocationAnalyticsService.trackNavigationClick();
      const success = await mapsService.launchNavigation(selectedFacility.latitude, selectedFacility.longitude);
      if (!success) {
        Alert.alert('Error', 'Could not open navigation application.');
      }
    }
  };

  const handleNavigateReport = async () => {
    if (selectedReport && selectedReport.latitude !== undefined && selectedReport.longitude !== undefined) {
      LocationAnalyticsService.trackNavigationClick();
      const success = await mapsService.launchNavigation(selectedReport.latitude, selectedReport.longitude);
      if (!success) {
        Alert.alert('Error', 'Could not open navigation application.');
      }
    }
  };

  if (loading || !userLocation) {
    return (
      <View style={styles.loadingContainer}>
        <ActivityIndicator size="large" color="#2E7D32" />
        <Text style={styles.loadingText}>Locating nearest recycling centers...</Text>
      </View>
    );
  }

  return (
    <View style={styles.container}>
      <MapView
        ref={mapRef}
        style={styles.map}
        initialRegion={{
          latitude: userLocation.latitude,
          longitude: userLocation.longitude,
          latitudeDelta: 0.06,
          longitudeDelta: 0.06,
        }}
        showsUserLocation
        showsMyLocationButton
        userInterfaceStyle={isDarkMode ? 'dark' : 'light'}
      >
        {filteredFacilities.map((facility) => (
          <FacilityMarker
            key={facility.id}
            facility={facility}
            onPress={() => handleFacilityPress(facility)}
          />
        ))}

        {filteredReports.map((report) => (
          <CommunityReportMarker
            key={report.id}
            report={report}
            onPress={() => handleReportPress(report)}
          />
        ))}
      </MapView>

      {/* Floating Filter and Search Bar */}
      <View style={styles.headerContainer}>
        <View style={styles.searchBarContainer}>
          <Ionicons name="search" size={20} color="#666" style={{ marginRight: 8 }} />
          <TextInput
            style={styles.searchInput}
            placeholder="Search nearest centers or materials..."
            value={searchQuery}
            onChangeText={(text) => {
              setSearchQuery(text);
              setSelectedFacility(null);
              setSelectedReport(null);
            }}
            placeholderTextColor="#888"
          />
          {searchQuery ? (
            <TouchableOpacity onPress={() => setSearchQuery('')} style={styles.clearButton}>
              <Ionicons name="close-circle" size={18} color="#888" />
            </TouchableOpacity>
          ) : null}
        </View>

        <ScrollView
          horizontal
          showsHorizontalScrollIndicator={false}
          style={styles.filterScrollView}
          contentContainerStyle={styles.filterContent}
        >
          <TouchableOpacity
            style={[styles.filterChip, filter === 'all' && styles.activeFilterChip]}
            onPress={() => {
              setFilter('all');
              setSelectedFacility(null);
              setSelectedReport(null);
            }}
          >
            <Ionicons name="apps-outline" size={14} color={filter === 'all' ? '#FFF' : '#555'} style={{ marginRight: 4 }} />
            <Text style={[styles.filterChipText, filter === 'all' && styles.activeFilterChipText]}>All</Text>
          </TouchableOpacity>
          <TouchableOpacity
            style={[styles.filterChip, filter === 'recycling' && styles.activeFilterChip]}
            onPress={() => {
              setFilter('recycling');
              setSelectedFacility(null);
              setSelectedReport(null);
            }}
          >
            <Ionicons name="repeat-outline" size={14} color={filter === 'recycling' ? '#FFF' : '#555'} style={{ marginRight: 4 }} />
            <Text style={[styles.filterChipText, filter === 'recycling' && styles.activeFilterChipText]}>Recycling</Text>
          </TouchableOpacity>
          <TouchableOpacity
            style={[styles.filterChip, filter === 'ewaste' && styles.activeFilterChip]}
            onPress={() => {
              setFilter('ewaste');
              setSelectedFacility(null);
              setSelectedReport(null);
            }}
          >
            <Ionicons name="hardware-chip-outline" size={14} color={filter === 'ewaste' ? '#FFF' : '#555'} style={{ marginRight: 4 }} />
            <Text style={[styles.filterChipText, filter === 'ewaste' && styles.activeFilterChipText]}>E-Waste</Text>
          </TouchableOpacity>
          <TouchableOpacity
            style={[styles.filterChip, filter === 'donation' && styles.activeFilterChip]}
            onPress={() => {
              setFilter('donation');
              setSelectedFacility(null);
              setSelectedReport(null);
            }}
          >
            <Ionicons name="gift-outline" size={14} color={filter === 'donation' ? '#FFF' : '#555'} style={{ marginRight: 4 }} />
            <Text style={[styles.filterChipText, filter === 'donation' && styles.activeFilterChipText]}>Donation</Text>
          </TouchableOpacity>
          <TouchableOpacity
            style={[styles.filterChip, filter === 'reports' && styles.activeFilterChip]}
            onPress={() => {
              setFilter('reports');
              setSelectedFacility(null);
              setSelectedReport(null);
            }}
          >
            <Ionicons name="alert-circle-outline" size={14} color={filter === 'reports' ? '#FFF' : '#555'} style={{ marginRight: 4 }} />
            <Text style={[styles.filterChipText, filter === 'reports' && styles.activeFilterChipText]}>Reports</Text>
          </TouchableOpacity>
        </ScrollView>
      </View>

      {/* Empty State Overlay */}
      {filteredFacilities.length === 0 && filteredReports.length === 0 && (
        <View style={styles.emptyStateOverlay}>
          <Text style={styles.emptyStateText}>No facilities or reports match your search.</Text>
        </View>
      )}

      {/* Bottom Horizontal Carousel of Nearest Centers when none is actively selected */}
      {!selectedFacility && !selectedReport && filteredFacilities.length > 0 && (
        <View style={styles.bottomCarouselContainer}>
          <View style={styles.carouselHeader}>
            <Text style={styles.carouselTitle}>Nearest Centers ({filteredFacilities.length})</Text>
            <Text style={styles.carouselHint}>Tap to view details & route</Text>
          </View>
          <ScrollView
            horizontal
            showsHorizontalScrollIndicator={false}
            contentContainerStyle={styles.carouselScroll}
          >
            {filteredFacilities.slice(0, 8).map((facility) => {
              const distanceKm = facility.distanceMeters
                ? (facility.distanceMeters / 1000).toFixed(1) + ' km'
                : 'Nearby';
              return (
                <TouchableOpacity
                  key={facility.id}
                  style={styles.facilityCardMini}
                  activeOpacity={0.88}
                  onPress={() => handleFacilityPress(facility)}
                >
                  <View style={styles.facilityCardTop}>
                    <View style={styles.typeBadge}>
                      <Text style={styles.typeBadgeText}>
                        {facility.type === 'ewaste_facility'
                          ? 'E-Waste'
                          : facility.type === 'donation_center'
                          ? 'Donation'
                          : 'Recycling'}
                      </Text>
                    </View>
                    <View style={styles.distanceBadge}>
                      <Ionicons name="navigate-outline" size={11} color="#2E7D32" style={{ marginRight: 2 }} />
                      <Text style={styles.distanceText}>{distanceKm}</Text>
                    </View>
                  </View>
                  <Text style={styles.miniCardName} numberOfLines={1}>
                    {facility.name}
                  </Text>
                  <Text style={styles.miniCardAddress} numberOfLines={1}>
                    {facility.address}
                  </Text>
                  {facility.acceptedMaterials && (
                    <Text style={styles.miniCardMaterials} numberOfLines={1}>
                      Accepts: {facility.acceptedMaterials.slice(0, 3).join(', ')}
                    </Text>
                  )}
                </TouchableOpacity>
              );
            })}
          </ScrollView>
        </View>
      )}

      {selectedFacility && (
        <View style={styles.detailsContainer}>
          <FacilityDetailsCard
            facility={selectedFacility}
            onClose={() => setSelectedFacility(null)}
            onNavigate={handleNavigate}
          />
        </View>
      )}

      {selectedReport && (
        <View style={styles.detailsContainer}>
          <CommunityReportDetailsCard
            report={selectedReport}
            onClose={() => setSelectedReport(null)}
            onNavigate={handleNavigateReport}
          />
        </View>
      )}
    </View>
  );
};

const styles = StyleSheet.create({
  container: {
    flex: 1,
  },
  map: {
    ...StyleSheet.absoluteFillObject,
  },
  loadingContainer: {
    flex: 1,
    justifyContent: 'center',
    alignItems: 'center',
    backgroundColor: '#F5F5F5',
  },
  loadingText: {
    marginTop: 16,
    fontSize: 16,
    color: '#2E7D32',
    fontWeight: '600',
  },
  headerContainer: {
    position: 'absolute',
    top: Platform.OS === 'ios' ? 50 : 20,
    left: 16,
    right: 16,
    zIndex: 10,
  },
  searchBarContainer: {
    flexDirection: 'row',
    backgroundColor: '#FFF',
    borderRadius: 14,
    alignItems: 'center',
    paddingHorizontal: 14,
    shadowColor: '#000',
    shadowOffset: { width: 0, height: 3 },
    shadowOpacity: 0.15,
    shadowRadius: 6,
    elevation: 5,
    height: 50,
  },
  searchInput: {
    flex: 1,
    fontSize: 14,
    color: '#212121',
  },
  clearButton: {
    padding: 6,
  },
  filterScrollView: {
    marginTop: 10,
  },
  filterContent: {
    paddingRight: 16,
  },
  filterChip: {
    flexDirection: 'row',
    alignItems: 'center',
    backgroundColor: '#FFF',
    paddingHorizontal: 14,
    paddingVertical: 7,
    borderRadius: 20,
    marginRight: 8,
    shadowColor: '#000',
    shadowOffset: { width: 0, height: 2 },
    shadowOpacity: 0.1,
    shadowRadius: 4,
    elevation: 3,
    borderWidth: 1,
    borderColor: '#E0E0E0',
  },
  activeFilterChip: {
    backgroundColor: '#2E7D32',
    borderColor: '#2E7D32',
  },
  filterChipText: {
    fontSize: 12,
    color: '#424242',
    fontWeight: '600',
  },
  activeFilterChipText: {
    color: '#FFF',
  },
  emptyStateOverlay: {
    position: 'absolute',
    top: Platform.OS === 'ios' ? 170 : 140,
    left: 32,
    right: 32,
    backgroundColor: 'rgba(0, 0, 0, 0.75)',
    paddingHorizontal: 16,
    paddingVertical: 10,
    borderRadius: 20,
    alignItems: 'center',
  },
  emptyStateText: {
    color: '#FFF',
    fontSize: 13,
    fontWeight: '500',
  },
  bottomCarouselContainer: {
    position: 'absolute',
    bottom: 12,
    left: 0,
    right: 0,
    zIndex: 9,
  },
  carouselHeader: {
    flexDirection: 'row',
    justifyContent: 'space-between',
    alignItems: 'center',
    paddingHorizontal: 16,
    marginBottom: 6,
  },
  carouselTitle: {
    fontSize: 13,
    fontWeight: '700',
    color: '#1B5E20',
    backgroundColor: 'rgba(255,255,255,0.92)',
    paddingHorizontal: 10,
    paddingVertical: 3,
    borderRadius: 12,
    overflow: 'hidden',
  },
  carouselHint: {
    fontSize: 11,
    color: '#555',
    backgroundColor: 'rgba(255,255,255,0.88)',
    paddingHorizontal: 8,
    paddingVertical: 2,
    borderRadius: 10,
    overflow: 'hidden',
  },
  carouselScroll: {
    paddingHorizontal: 12,
    paddingBottom: 4,
    gap: 10,
  },
  facilityCardMini: {
    width: 260,
    backgroundColor: '#ffffff',
    borderRadius: 14,
    padding: 12,
    shadowColor: '#000',
    shadowOffset: { width: 0, height: 3 },
    shadowOpacity: 0.16,
    shadowRadius: 5,
    elevation: 4,
    borderWidth: 1,
    borderColor: '#E8F5E9',
  },
  facilityCardTop: {
    flexDirection: 'row',
    justifyContent: 'space-between',
    alignItems: 'center',
    marginBottom: 6,
  },
  typeBadge: {
    backgroundColor: '#E8F5E9',
    paddingHorizontal: 8,
    paddingVertical: 2,
    borderRadius: 6,
  },
  typeBadgeText: {
    fontSize: 11,
    fontWeight: '700',
    color: '#2E7D32',
  },
  distanceBadge: {
    flexDirection: 'row',
    alignItems: 'center',
    backgroundColor: '#F1F8E9',
    paddingHorizontal: 6,
    paddingVertical: 2,
    borderRadius: 6,
  },
  distanceText: {
    fontSize: 11,
    fontWeight: '600',
    color: '#2E7D32',
  },
  miniCardName: {
    fontSize: 14,
    fontWeight: '700',
    color: '#212121',
    marginBottom: 2,
  },
  miniCardAddress: {
    fontSize: 11,
    color: '#757575',
    marginBottom: 4,
  },
  miniCardMaterials: {
    fontSize: 10,
    color: '#388E3C',
    fontWeight: '500',
  },
  detailsContainer: {
    position: 'absolute',
    bottom: 0,
    left: 0,
    right: 0,
    zIndex: 20,
  },
});

export default MapScreen;
