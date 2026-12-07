import { Facility, FacilityType, OpeningHours } from '../../types/Facility';
import { mapsService } from '../location/mapsService';
import { facilityRepository } from '../firebase/facilityRepository';
import { firestoreService } from '../firebase/firestoreService';

export interface FacilityProvider {
  searchNearby(
    latitude: number,
    longitude: number,
    radiusMeters: number,
    type?: FacilityType
  ): Promise<Facility[]>;
}

const MOCK_FACILITIES: Facility[] = [
  {
    id: '1',
    name: 'Green Earth Recycling Center',
    type: 'recycling_center',
    latitude: 37.7749,
    longitude: -122.4194,
    address: '123 Eco Way, San Francisco, CA 94102',
    phone: '+1 415-555-0101',
    website: 'https://example.com/greenearth',
    openingHours: 'Mon-Fri: 8AM-5PM, Sat: 9AM-2PM',
    acceptedMaterials: ['plastic', 'glass', 'paper', 'cardboard'],
    verified: true,
    isActive: true,
  },
  {
    id: '2',
    name: 'E-Waste Solutions',
    type: 'ewaste_facility',
    latitude: 37.7849,
    longitude: -122.4094,
    address: '456 Tech Blvd, San Francisco, CA 94105',
    phone: '+1 415-555-0202',
    website: 'https://example.com/ewastesolutions',
    openingHours: 'Mon-Sat: 10AM-6PM',
    acceptedMaterials: ['electronic', 'battery', 'metal'],
    verified: true,
    isActive: true,
  },
  {
    id: '3',
    name: 'City Compost & Yard Waste',
    type: 'recycling_center',
    latitude: 37.7649,
    longitude: -122.4294,
    address: '789 Nature Ln, San Francisco, CA 94103',
    phone: '+1 415-555-0303',
    website: 'https://example.com/citycompost',
    openingHours: 'Tue-Sun: 7AM-3PM',
    acceptedMaterials: ['organic', 'compost', 'wood'],
    verified: false,
    isActive: true,
  },
  {
    id: '4',
    name: 'SF Community Donation Center',
    type: 'donation_center',
    latitude: 37.7799,
    longitude: -122.4144,
    address: '321 Hope St, San Francisco, CA 94103',
    phone: '+1 415-555-0404',
    website: 'https://example.com/donation',
    openingHours: 'Mon-Sun: 9AM-5PM',
    acceptedMaterials: ['clothing', 'furniture', 'book'],
    verified: true,
    isActive: true,
  },
  {
    id: 'in-1',
    name: 'EcoSnap Material Recovery & Recycling Hub',
    type: 'recycling_center',
    latitude: 12.9716,
    longitude: 77.5946,
    address: 'MG Road Clean Energy Station, Bengaluru 560001',
    phone: '+91 80 2558 0001',
    website: 'https://ecosnap.app/centers/bengaluru-1',
    openingHours: 'Mon-Sat: 8AM-6PM',
    acceptedMaterials: ['plastic', 'glass', 'paper', 'cardboard', 'metal'],
    verified: true,
    isActive: true,
  },
  {
    id: 'in-2',
    name: 'City E-Waste & Electronics Drop-off Hub',
    type: 'ewaste_facility',
    latitude: 12.9786,
    longitude: 77.6026,
    address: 'Tech Innovation Park, Gate 2 Drop-off, Bengaluru 560051',
    phone: '+91 80 9876 5432',
    website: 'https://ecosnap.app/centers/bengaluru-ewaste',
    openingHours: 'Mon-Sun: 9AM-7PM',
    acceptedMaterials: ['electronic', 'battery', 'metal'],
    verified: true,
    isActive: true,
  },
  {
    id: 'in-3',
    name: 'Community Compost & Organic Waste Yard',
    type: 'recycling_center',
    latitude: 12.9646,
    longitude: 77.5876,
    address: 'Lalbagh Eco Composting Trail, Bengaluru 560004',
    phone: '+91 80 5555 1234',
    website: 'https://ecosnap.app/centers/bengaluru-compost',
    openingHours: 'Tue-Sun: 7AM-4PM',
    acceptedMaterials: ['organic', 'compost', 'wood'],
    verified: true,
    isActive: true,
  },
  {
    id: 'in-4',
    name: 'EcoSnap Green Donation & Reuse Center',
    type: 'donation_center',
    latitude: 12.9696,
    longitude: 77.5896,
    address: 'Civic Center Road, Community Hall, Bengaluru 560002',
    phone: '+91 80 4444 8888',
    website: 'https://ecosnap.app/centers/bengaluru-donation',
    openingHours: 'Mon-Sun: 9AM-5PM',
    acceptedMaterials: ['clothing', 'furniture', 'book', 'plastic'],
    verified: true,
    isActive: true,
  },
  {
    id: 'in-5',
    name: 'BBMP Dry Waste Collection Centre (DWCC)',
    type: 'recycling_center',
    latitude: 12.9784,
    longitude: 77.6408,
    address: '100ft Road, Indiranagar, Bengaluru 560038',
    phone: '+91 80 2266 0000',
    website: 'https://bbmp.gov.in/solid-waste',
    openingHours: 'Mon-Sat: 7AM-5PM',
    acceptedMaterials: ['plastic', 'paper', 'cardboard', 'metal', 'glass'],
    verified: true,
    isActive: true,
  },
  {
    id: 'in-6',
    name: 'Hasiru Dala E-Waste & Electronics Recycler',
    type: 'ewaste_facility',
    latitude: 12.9345,
    longitude: 77.6256,
    address: '80 Feet Rd, Koramangala 4th Block, Bengaluru 560034',
    phone: '+91 97421 12345',
    website: 'https://hasirudala.in',
    openingHours: 'Mon-Sat: 9AM-6PM',
    acceptedMaterials: ['electronic', 'battery', 'metal'],
    verified: true,
    isActive: true,
  },
  {
    id: 'in-7',
    name: 'Saahas Zero Waste Resource Recovery Facility',
    type: 'recycling_center',
    latitude: 12.8452,
    longitude: 77.6602,
    address: 'Electronic City Phase 1, Near Toll Plaza, Bengaluru 560100',
    phone: '+91 80 4168 9389',
    website: 'https://saahaszerowaste.com',
    openingHours: 'Mon-Fri: 8AM-6PM, Sat: 9AM-2PM',
    acceptedMaterials: ['plastic', 'glass', 'metal', 'cardboard'],
    verified: true,
    isActive: true,
  },
  {
    id: 'in-8',
    name: 'Daily Dump Organic Waste & Composting Depot',
    type: 'recycling_center',
    latitude: 12.9298,
    longitude: 77.5824,
    address: '14th Main, 4th Block, Jayanagar, Bengaluru 560011',
    phone: '+91 80 4115 8380',
    website: 'https://dailydump.org',
    openingHours: 'Tue-Sun: 7AM-3PM',
    acceptedMaterials: ['organic', 'compost', 'wood'],
    verified: true,
    isActive: true,
  },
  {
    id: 'in-9',
    name: 'EcoWise SafeDrop Battery & Hazardous Hub',
    type: 'ewaste_facility',
    latitude: 12.9116,
    longitude: 77.6474,
    address: '27th Main, Sector 1, HSR Layout, Bengaluru 560102',
    phone: '+91 98860 55443',
    website: 'https://ecowise.org.in',
    openingHours: 'Mon-Sun: 9AM-7PM',
    acceptedMaterials: ['battery', 'electronic'],
    verified: true,
    isActive: true,
  },
  {
    id: 'in-10',
    name: 'Goonj Dropping Center - Clothes & Dry Goods',
    type: 'donation_center',
    latitude: 12.9986,
    longitude: 77.5704,
    address: '8th Cross, Sampige Road, Malleshwaram, Bengaluru 560003',
    phone: '+91 80 2345 6789',
    website: 'https://goonj.org',
    openingHours: 'Mon-Sun: 9:30AM-5:30PM',
    acceptedMaterials: ['clothing', 'furniture', 'book', 'paper'],
    verified: true,
    isActive: true,
  },
  {
    id: 'in-11',
    name: 'ITC WOW (Wellbeing Out of Waste) Depot',
    type: 'recycling_center',
    latitude: 12.9698,
    longitude: 77.7499,
    address: 'Whitefield Main Road, Bengaluru 560066',
    phone: '+91 80 2500 1122',
    website: 'https://itcportal.com/sustainability/wow',
    openingHours: 'Mon-Sat: 8AM-5PM',
    acceptedMaterials: ['paper', 'cardboard', 'plastic'],
    verified: true,
    isActive: true,
  },
  {
    id: 'in-12',
    name: 'Clean India E-Waste Recycler Hub',
    type: 'ewaste_facility',
    latitude: 12.9553,
    longitude: 77.6984,
    address: 'Outer Ring Road, Marathahalli, Bengaluru 560037',
    phone: '+91 80 9988 7766',
    website: 'https://ecosnap.app/centers/marathahalli',
    openingHours: 'Mon-Sat: 9AM-6PM',
    acceptedMaterials: ['electronic', 'battery', 'metal'],
    verified: true,
    isActive: true,
  },
  {
    id: 'in-13',
    name: 'Brookfield E-Waste & Clean Tech Hub',
    type: 'ewaste_facility',
    latitude: 12.9715,
    longitude: 77.7170,
    address: 'ITPL Main Road, Brookfield, Bengaluru 560066',
    phone: '+91 80 4123 4567',
    website: 'https://ecosnap.app/centers/brookfield',
    openingHours: 'Mon-Sat: 9AM-7PM',
    acceptedMaterials: ['electronic', 'battery', 'metal', 'plastic'],
    verified: true,
    isActive: true,
  },
  {
    id: 'in-14',
    name: 'Hoodi BBMP Dry Waste Collection Centre (DWCC)',
    type: 'recycling_center',
    latitude: 12.9910,
    longitude: 77.7120,
    address: 'Hoodi Circle, Mahadevapura, Bengaluru 560048',
    phone: '+91 80 2266 1122',
    website: 'https://bbmp.gov.in/solid-waste',
    openingHours: 'Mon-Sat: 7AM-5PM',
    acceptedMaterials: ['plastic', 'paper', 'cardboard', 'glass', 'metal'],
    verified: true,
    isActive: true,
  },
  {
    id: 'in-15',
    name: 'Bellandur EcoDrop Electronics & Hazardous Hub',
    type: 'ewaste_facility',
    latitude: 12.9260,
    longitude: 77.6840,
    address: 'Near RMZ Ecoworld, Bellandur, Bengaluru 560103',
    phone: '+91 98860 12345',
    website: 'https://ecosnap.app/centers/bellandur',
    openingHours: 'Mon-Sun: 9AM-8PM',
    acceptedMaterials: ['electronic', 'battery', 'metal'],
    verified: true,
    isActive: true,
  },
  {
    id: 'in-16',
    name: 'Mahadevapura Community Donation & Reuse Depot',
    type: 'donation_center',
    latitude: 12.9860,
    longitude: 77.7010,
    address: 'Main Road, Mahadevapura, Bengaluru 560048',
    phone: '+91 80 4455 6677',
    website: 'https://ecosnap.app/centers/mahadevapura-donation',
    openingHours: 'Mon-Sun: 9AM-6PM',
    acceptedMaterials: ['clothing', 'furniture', 'book', 'plastic'],
    verified: true,
    isActive: true,
  },
];

export function validateFacility(facility: any, isUpdate = false, adminOverride = false, currentStatus?: string) {
  // Common validations
  if (!isUpdate) {
    if (!facility.name || typeof facility.name !== 'string' || facility.name.trim() === '') {
      throw new Error('Invalid name: must be a non-empty string');
    }
    if (!facility.type || !['recycling_center', 'ewaste_facility', 'donation_center'].includes(facility.type)) {
      throw new Error('Invalid type: must be one of recycling_center, ewaste_facility, donation_center');
    }
    if (!facility.address || typeof facility.address !== 'string' || facility.address.trim() === '') {
      throw new Error('Invalid address: must be a non-empty string');
    }
    if (facility.latitude === undefined || facility.longitude === undefined) {
      throw new Error('Coordinates are required');
    }
  }

  if (facility.name !== undefined && (typeof facility.name !== 'string' || facility.name.trim() === '')) {
    throw new Error('Invalid name: must be a non-empty string');
  }

  if (facility.type !== undefined && !['recycling_center', 'ewaste_facility', 'donation_center'].includes(facility.type)) {
    throw new Error('Invalid type: must be one of recycling_center, ewaste_facility, donation_center');
  }

  if (facility.address !== undefined && (typeof facility.address !== 'string' || facility.address.trim() === '')) {
    throw new Error('Invalid address: must be a non-empty string');
  }

  // Coordinates validation
  if (facility.latitude !== undefined || facility.longitude !== undefined) {
    const lat = facility.latitude;
    const lon = facility.longitude;

    if (typeof lat !== 'number' || typeof lon !== 'number' || isNaN(lat) || isNaN(lon) || !isFinite(lat) || !isFinite(lon)) {
      throw new Error('Invalid coordinates: latitude and longitude must be valid finite numbers');
    }

    if (lat < -90 || lat > 90) {
      throw new Error('Invalid latitude: must be between -90 and 90');
    }

    if (lon < -180 || lon > 180) {
      throw new Error('Invalid longitude: must be between -180 and 180');
    }
  }

  // Accepted Materials validation
  if (facility.acceptedMaterials !== undefined) {
    if (!Array.isArray(facility.acceptedMaterials)) {
      throw new Error('Invalid acceptedMaterials: must be an array of strings');
    }
    facility.acceptedMaterials.forEach((material: any) => {
      if (typeof material !== 'string' || material.trim() === '') {
        throw new Error('Invalid material: must be a non-empty string');
      }
    });
  }

  // Opening Hours validation
  if (facility.openingHours !== undefined && facility.openingHours !== null) {
    if (typeof facility.openingHours === 'object') {
      const oh = facility.openingHours;
      const days = ['monday', 'tuesday', 'wednesday', 'thursday', 'friday', 'saturday', 'sunday'];
      days.forEach((day) => {
        const val = oh[day];
        if (val !== undefined && val !== null) {
          if (typeof val.open !== 'string' || typeof val.close !== 'string') {
            throw new Error(`Invalid opening hours for ${day}: open and close times must be strings`);
          }
        }
      });
    } else if (typeof facility.openingHours !== 'string') {
      throw new Error('Invalid openingHours: must be a structured object or a string');
    }
  }

  if (facility.status !== undefined && !['pending', 'review', 'verified', 'active', 'inactive', 'suspended'].includes(facility.status)) {
    throw new Error('Invalid status: must be one of pending, review, verified, active, inactive, suspended');
  }

  // Privileged fields validation: Enforce strict constraints to prevent clients
  // from self-verifying, editing ratings, or modifying review count directly.
  // These operations are protected client-side via this validation and server-side
  // using Firestore rules that block direct writes to the facilities collection.
  if (!adminOverride) {
    if (facility.verified !== undefined && facility.verified !== false) {
      throw new Error('Permission denied: Ordinary users cannot verify facilities');
    }
    if (facility.rating !== undefined && facility.rating !== 0) {
      throw new Error('Permission denied: Ordinary users cannot modify facility rating');
    }
    if (facility.reviewCount !== undefined && facility.reviewCount !== 0) {
      throw new Error('Permission denied: Ordinary users cannot modify facility reviewCount');
    }
    if (facility.status !== undefined && facility.status !== 'pending') {
      throw new Error('Permission denied: Ordinary users cannot set facility status');
    }
  }

  const VALID_TRANSITIONS: Record<string, string[]> = {
    pending: ['review', 'inactive'],
    review: ['verified', 'inactive'],
    verified: ['active', 'inactive'],
    active: ['inactive', 'suspended'],
    suspended: ['active', 'inactive'],
    inactive: ['pending', 'review', 'active'],
  };

  if (isUpdate && facility.status !== undefined && currentStatus !== undefined) {
    if (currentStatus !== facility.status) {
      const allowed = VALID_TRANSITIONS[currentStatus] || [];
      if (!allowed.includes(facility.status)) {
        throw new Error(`Invalid status transition from ${currentStatus} to ${facility.status}`);
      }
    }
  }
}

export function isFacilityOpen(facility: Facility, date = new Date()): boolean {
  const oh = facility.openingHours;
  if (!oh) return false;
  if (typeof oh === 'string') {
    return oh.toLowerCase().includes('24');
  }

  if (oh.is24Hours) return true;

  const dayOfWeek = date.toLocaleDateString('en-US', { weekday: 'long' }).toLowerCase() as
    | 'monday'
    | 'tuesday'
    | 'wednesday'
    | 'thursday'
    | 'friday'
    | 'saturday'
    | 'sunday';

  const range = oh[dayOfWeek];
  if (!range) return false; // Closed today

  const openTime = range.open;
  const closeTime = range.close;

  if (!openTime || !closeTime) return false;

  const currentHours = date.getHours().toString().padStart(2, '0');
  const currentMinutes = date.getMinutes().toString().padStart(2, '0');
  const currentTimeStr = `${currentHours}:${currentMinutes}`;

  return currentTimeStr >= openTime && currentTimeStr <= closeTime;
}

export class LocalFacilityProvider implements FacilityProvider {
  async searchNearby(
    latitude: number,
    longitude: number,
    radiusMeters: number,
    type?: FacilityType
  ): Promise<Facility[]> {
    // Simulate minor network delay
    await new Promise((resolve) => setTimeout(resolve, 50));

    const center = { latitude, longitude };
    const matches = MOCK_FACILITIES.filter((f) => {
      let fType = f.type;
      if (type && fType !== type) {
        return false;
      }

      const distance = mapsService.calculateDistanceMeters(center, {
        latitude: f.latitude,
        longitude: f.longitude,
      });

      if (distance <= radiusMeters) {
        f.distanceMeters = distance;
        return true;
      }
      return false;
    });

    matches.sort((a, b) => (a.distanceMeters || 0) - (b.distanceMeters || 0));
    return matches;
  }
}

export class HybridFacilityProvider implements FacilityProvider {
  private firestoreProvider = new FirestoreFacilityProvider();
  private localProvider = new LocalFacilityProvider();

  async searchNearby(
    latitude: number,
    longitude: number,
    radiusMeters: number,
    type?: FacilityType
  ): Promise<Facility[]> {
    // 1. Instantly query raw local facilities
    const localResults = await this.localProvider.searchNearby(latitude, longitude, radiusMeters, type);

    // 2. Query Firestore with a fast 1500ms timeout, merging results if available
    try {
      const firestorePromise = this.firestoreProvider.searchNearby(latitude, longitude, radiusMeters, type);
      const timeoutPromise = new Promise<Facility[]>((resolve) => setTimeout(() => resolve([]), 1500));
      const remoteResults = await Promise.race([firestorePromise, timeoutPromise]);

      if (remoteResults && remoteResults.length > 0) {
        const seen = new Set(localResults.map((f) => f.id));
        const merged = [...localResults];
        for (const f of remoteResults) {
          if (!seen.has(f.id)) {
            merged.push(f);
            seen.add(f.id);
          }
        }
        merged.sort((a, b) => (a.distanceMeters || 0) - (b.distanceMeters || 0));
        return merged;
      }
    } catch (e) {
      // Graceful fallback to raw local facilities if Firestore is unpopulated or offline
    }
    return localResults;
  }
}

export class FirestoreFacilityProvider implements FacilityProvider {
  async searchNearby(
    latitude: number,
    longitude: number,
    radiusMeters: number,
    type?: FacilityType
  ): Promise<Facility[]> {
    const result = await facilityRepository.list({ type, activeOnly: true, limit: 50 });
    const center = { latitude, longitude };

    return result.items
      .map((f) => {
        const dist = mapsService.calculateDistanceMeters(center, {
          latitude: f.latitude,
          longitude: f.longitude,
        });
        return { ...f, distanceMeters: dist };
      })
      .filter((f) => f.distanceMeters !== undefined && f.distanceMeters <= radiusMeters);
  }
}

class FacilityServiceImpl {
  private provider: FacilityProvider;

  constructor(provider: FacilityProvider) {
    this.provider = provider;
  }

  setProvider(provider: FacilityProvider) {
    this.provider = provider;
  }

  async createFacility(
    input: Omit<Facility, 'id' | 'createdAt' | 'updatedAt'>,
    adminOverride = false
  ): Promise<string> {
    validateFacility(input, false, adminOverride);

    const facilityData = {
      ...input,
      verified: input.verified ?? false,
      rating: input.rating ?? 0,
      reviewCount: input.reviewCount ?? 0,
      status: input.status ?? 'pending',
      isActive: input.isActive ?? true,
    };

    return await facilityRepository.create(facilityData);
  }

  async updateFacility(
    id: string,
    updates: Partial<Facility>,
    adminOverride = false
  ): Promise<void> {
    const existing = await facilityRepository.get(id);
    if (!existing) {
      throw new Error('Facility not found');
    }

    validateFacility(updates, true, adminOverride, existing.status);

    await facilityRepository.update(id, updates);
  }

  async getFacilityById(id: string): Promise<Facility | null> {
    if (!id || typeof id !== 'string' || id.trim() === '') {
      throw new Error('Invalid facility ID: must be a non-empty string');
    }
    return await facilityRepository.get(id);
  }

  async listFacilities(filters?: {
    type?: FacilityType;
    activeOnly?: boolean;
    verifiedOnly?: boolean;
    limit?: number;
    cursor?: any;
  }): Promise<{ items: Facility[]; lastVisible: any | null }> {
    return await facilityRepository.list(filters);
  }

  async getFacilitiesByType(type: FacilityType): Promise<Facility[]> {
    if (!type || !['recycling_center', 'ewaste_facility', 'donation_center'].includes(type)) {
      throw new Error('Invalid type: must be one of recycling_center, ewaste_facility, donation_center');
    }
    const result = await facilityRepository.list({ type, activeOnly: true, limit: 50 });
    return result.items;
  }

  isFacilityOpen(facility: Facility, date = new Date()): boolean {
    return isFacilityOpen(facility, date);
  }

  async getFacilityRating(facilityId: string): Promise<{ averageRating: number; reviewCount: number }> {
    const facility = await this.getFacilityById(facilityId);
    if (!facility) {
      throw new Error('Facility not found');
    }

    if (facility.rating !== undefined && facility.reviewCount !== undefined && facility.reviewCount > 0) {
      return {
        averageRating: facility.rating,
        reviewCount: facility.reviewCount,
      };
    }

    const reviewsResult = await firestoreService.getFacilityReviews(facilityId);
    let total = 0;
    reviewsResult.items.forEach((r) => (total += r.rating));
    const count = reviewsResult.items.length;
    const avg = count > 0 ? Math.round((total / count) * 10) / 10 : 0;

    return {
      averageRating: avg,
      reviewCount: count,
    };
  }

  async checkDuplicate(name: string, latitude: number, longitude: number): Promise<Facility | null> {
    const result = await facilityRepository.list({ activeOnly: true, limit: 100 });
    const center = { latitude, longitude };

    const duplicates = result.items.filter((f) => {
      const nameMatch = f.name.toLowerCase().trim() === name.toLowerCase().trim();
      const dist = mapsService.calculateDistanceMeters(center, {
        latitude: f.latitude,
        longitude: f.longitude,
      });
      return nameMatch || dist <= 100;
    });

    return duplicates.length > 0 ? duplicates[0] : null;
  }

  async searchNearbyFacilities(
    latitude: number,
    longitude: number,
    radiusMeters: number,
    type?: FacilityType
  ): Promise<Facility[]> {
    // Radius validation
    if (radiusMeters <= 0 || radiusMeters > 100000) {
      throw new Error('Invalid radius: must be between 1 and 100000 meters');
    }

    // Maps Integration: Validate coordinates using mapsService before calling provider
    if (!mapsService.validateCoordinates({ latitude, longitude })) {
      throw new Error('Invalid coordinates for facility search');
    }

    try {
      const timeoutPromise = new Promise<Facility[]>((resolve) =>
        setTimeout(async () => {
          const fallback = new LocalFacilityProvider();
          resolve(await fallback.searchNearby(latitude, longitude, radiusMeters, type));
        }, 3000)
      );

      const facilities = await Promise.race([
        this.provider.searchNearby(latitude, longitude, radiusMeters, type),
        timeoutPromise,
      ]);

      return [...facilities].sort((a, b) => (a.distanceMeters || 0) - (b.distanceMeters || 0));
    } catch (error) {
      console.warn('Falling back to local facilities after searchNearbyFacilities error:', error);
      const fallback = new LocalFacilityProvider();
      return fallback.searchNearby(latitude, longitude, radiusMeters, type);
    }
  }

  async searchFacilities(params: {
    query?: string;
    type?: FacilityType;
    material?: string;
    verifiedOnly?: boolean;
    activeOnly?: boolean;
    latitude?: number;
    longitude?: number;
    radiusMeters?: number;
    limit?: number;
    cursor?: any;
  }): Promise<{ items: Facility[]; lastVisible: any | null }> {
    if (params.radiusMeters !== undefined && (params.radiusMeters <= 0 || params.radiusMeters > 100000)) {
      throw new Error('Invalid radius: must be between 1 and 100000 meters');
    }
    if (params.latitude !== undefined || params.longitude !== undefined) {
      if (params.latitude === undefined || params.longitude === undefined) {
        throw new Error('Both latitude and longitude are required for location filtering');
      }
      if (!mapsService.validateCoordinates({ latitude: params.latitude, longitude: params.longitude })) {
        throw new Error('Invalid coordinates for search');
      }
    }

    try {
      const listParams = {
        type: params.type,
        activeOnly: params.activeOnly ?? true,
        verifiedOnly: params.verifiedOnly,
        limit: params.limit || 50,
        cursor: params.cursor,
      };

      const result = await facilityRepository.list(listParams);
      let items = result.items;

      if (params.query && params.query.trim()) {
        const q = params.query.trim().toLowerCase();
        items = items.filter(
          (f) =>
            f.name.toLowerCase().includes(q) ||
            f.address.toLowerCase().includes(q) ||
            (f.description && f.description.toLowerCase().includes(q))
        );
      }

      if (params.material && params.material.trim()) {
        const m = params.material.trim().toLowerCase();
        items = items.filter(
          (f) =>
            f.acceptedMaterials &&
            f.acceptedMaterials.some((mat) => mat.toLowerCase().includes(m))
        );
      }

      if (params.latitude !== undefined && params.longitude !== undefined) {
        const center = { latitude: params.latitude, longitude: params.longitude };
        const radius = params.radiusMeters || 10000;

        items = items
          .map((f) => {
            const dist = mapsService.calculateDistanceMeters(center, {
              latitude: f.latitude,
              longitude: f.longitude,
            });
            return { ...f, distanceMeters: dist };
          })
          .filter((f) => f.distanceMeters !== undefined && f.distanceMeters <= radius);

        items.sort((a, b) => (a.distanceMeters || 0) - (b.distanceMeters || 0));
      }

      return {
        items,
        lastVisible: result.lastVisible,
      };
    } catch (error) {
      console.error('Error in searchFacilities:', error);
      throw error;
    }
  }
}

export const facilityService = new FacilityServiceImpl(new HybridFacilityProvider());
