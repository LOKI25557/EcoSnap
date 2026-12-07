import React, { useState } from 'react';
import {
  ScrollView,
  StyleSheet,
  Text,
  View,
  Image,
  Alert,
  TouchableOpacity,
} from 'react-native';
import { CameraView } from 'expo-camera';
import { Ionicons } from '@expo/vector-icons';
import Card from '../components/Card';
import LoadingState from '../components/common/LoadingState';
import DetectionCard from '../components/DetectionCard';
import { useApp } from '../context/AppContext';
import { pipelineService } from '../services/ai/pipelineService';
import { DetectionError } from '../services/ai/detectionService';
import { useCamera } from '../hooks/useCamera';
import { DetectionResponse } from '../types/DetectionResult';
import { BarcodeScanningResult } from 'expo-camera';

const CameraScreen = () => {
  const { addScan } = useApp();
  const [isScanning, setIsScanning] = useState(false);
  const [currentDetection, setCurrentDetection] = useState<DetectionResponse | null>(null);

  const {
    permission,
    requestPermission,
    cameraRef,
    capturedImage,
    takePicture,
    retakePicture,
    onCameraReady,
  } = useCamera();

  const handleRetake = () => {
    setCurrentDetection(null);
    retakePicture();
  };

  const handleBarcodeScanned = (result: BarcodeScanningResult) => {
    if (isScanning || currentDetection || capturedImage) return;
    Alert.alert('Barcode Scanned', `Type: ${result.type}\nData: ${result.data}`);
  };

  const handleCapture = async () => {
    if (isScanning) return;
    setIsScanning(true);
    setCurrentDetection(null);

    try {
      const photo = await takePicture();
      if (photo && photo.uri) {
        const { response, wasteItem } = await pipelineService.processImage(photo.uri, {
          width: photo.width,
          height: photo.height,
        });

        addScan(wasteItem);
        setCurrentDetection(response);
      }
    } catch (error) {
      if (error instanceof DetectionError) {
        Alert.alert('Detection Failed', error.message);
      } else {
        Alert.alert('Error', 'An unexpected error occurred during analysis.');
      }
      console.error('Failed to run scan:', error);
    } finally {
      setIsScanning(false);
    }
  };

  if (!permission) {
    return (
      <View style={styles.centerContainer}>
        <LoadingState message="Requesting camera permission..." />
      </View>
    );
  }

  if (!permission.granted) {
    return (
      <View style={styles.centerContainer}>
        <Ionicons name="camera-outline" size={48} color="#2E7D32" style={{ marginBottom: 12 }} />
        <Text style={styles.message}>We need your camera permission to identify waste materials</Text>
        <TouchableOpacity style={styles.grantButton} onPress={requestPermission}>
          <Text style={styles.grantButtonText}>Grant Camera Permission</Text>
        </TouchableOpacity>
      </View>
    );
  }

  return (
    <ScrollView contentContainerStyle={styles.container}>
      <View style={styles.headerRow}>
        <View>
          <Text style={styles.title}>AI Waste Scanner</Text>
          <Text style={styles.subtitle}>Point camera at waste item & tap capture</Text>
        </View>
        <View style={styles.tfliteBadge}>
          <Ionicons name="hardware-chip-outline" size={13} color="#2E7D32" style={{ marginRight: 4 }} />
          <Text style={styles.tfliteBadgeText}>TFLite On-Device</Text>
        </View>
      </View>

      <Card style={styles.cameraCard}>
        {!capturedImage ? (
          <View style={styles.cameraContainer}>
            <CameraView
              style={styles.camera}
              facing="back"
              ref={cameraRef}
              onCameraReady={onCameraReady}
              barcodeScannerSettings={{
                barcodeTypes: ['qr', 'ean13', 'ean8', 'upc_a', 'upc_e'],
              }}
              onBarcodeScanned={handleBarcodeScanned}
            />
            {/* Viewfinder Overlay Guide */}
            <View style={styles.viewfinderBox} pointerEvents="none">
              <View style={[styles.corner, styles.cornerTL]} />
              <View style={[styles.corner, styles.cornerTR]} />
              <View style={[styles.corner, styles.cornerBL]} />
              <View style={[styles.corner, styles.cornerBR]} />
            </View>

            {/* Shutter Button */}
            <View style={styles.cameraOverlay}>
              <TouchableOpacity
                style={styles.shutterButton}
                activeOpacity={0.8}
                onPress={handleCapture}
                disabled={isScanning}
              >
                <View style={styles.shutterRing}>
                  <Ionicons name="camera" size={28} color="#ffffff" />
                </View>
              </TouchableOpacity>
            </View>
          </View>
        ) : (
          <View style={styles.previewContainer}>
            <Image source={{ uri: capturedImage.uri }} style={styles.previewImage} />
            <View style={styles.previewOverlay}>
              <TouchableOpacity style={styles.rescanButton} onPress={handleRetake}>
                <Ionicons name="refresh" size={16} color="#ffffff" style={{ marginRight: 6 }} />
                <Text style={styles.rescanButtonText}>Scan Another Item</Text>
              </TouchableOpacity>
            </View>
          </View>
        )}
      </Card>

      {isScanning ? (
        <View style={styles.loadingBox}>
          <LoadingState message="Classifying waste with TensorFlow Lite..." />
        </View>
      ) : null}

      {currentDetection && (
        <View style={styles.detectionSection}>
          <DetectionCard response={currentDetection} />
          <TouchableOpacity style={styles.scanMoreButton} onPress={handleRetake}>
            <Ionicons name="camera" size={18} color="#2E7D32" style={{ marginRight: 8 }} />
            <Text style={styles.scanMoreButtonText}>Scan Another Item</Text>
          </TouchableOpacity>
        </View>
      )}

      <View style={{ height: 24 }} />
    </ScrollView>
  );
};

const styles = StyleSheet.create({
  container: {
    padding: 16,
    gap: 12,
    backgroundColor: '#F7F9F6',
    flexGrow: 1,
  },
  centerContainer: {
    flex: 1,
    justifyContent: 'center',
    alignItems: 'center',
    backgroundColor: '#F7F9F6',
    padding: 24,
  },
  headerRow: {
    flexDirection: 'row',
    justifyContent: 'space-between',
    alignItems: 'center',
    marginBottom: 4,
  },
  title: {
    fontSize: 22,
    fontWeight: '700',
    color: '#1B3B22',
  },
  subtitle: {
    fontSize: 12,
    color: '#666',
    marginTop: 2,
  },
  tfliteBadge: {
    flexDirection: 'row',
    alignItems: 'center',
    backgroundColor: '#E8F5E9',
    paddingHorizontal: 8,
    paddingVertical: 4,
    borderRadius: 8,
  },
  tfliteBadgeText: {
    fontSize: 11,
    fontWeight: '700',
    color: '#2E7D32',
  },
  message: {
    textAlign: 'center',
    marginBottom: 20,
    fontSize: 15,
    color: '#2d4137',
    lineHeight: 22,
  },
  grantButton: {
    backgroundColor: '#2E7D32',
    paddingHorizontal: 20,
    paddingVertical: 12,
    borderRadius: 24,
  },
  grantButtonText: {
    color: '#ffffff',
    fontWeight: '700',
    fontSize: 14,
  },
  cameraCard: {
    padding: 0,
    overflow: 'hidden',
    backgroundColor: '#000',
    borderRadius: 18,
    elevation: 4,
    shadowColor: '#000',
    shadowOffset: { width: 0, height: 3 },
    shadowOpacity: 0.2,
    shadowRadius: 6,
  },
  cameraContainer: {
    height: 420,
    position: 'relative',
  },
  camera: {
    flex: 1,
  },
  viewfinderBox: {
    position: 'absolute',
    top: '18%',
    left: '12%',
    right: '12%',
    height: '52%',
    justifyContent: 'space-between',
  },
  corner: {
    width: 28,
    height: 28,
    borderColor: 'rgba(255, 255, 255, 0.85)',
  },
  cornerTL: {
    position: 'absolute',
    top: 0,
    left: 0,
    borderTopWidth: 3,
    borderLeftWidth: 3,
  },
  cornerTR: {
    position: 'absolute',
    top: 0,
    right: 0,
    borderTopWidth: 3,
    borderRightWidth: 3,
  },
  cornerBL: {
    position: 'absolute',
    bottom: 0,
    left: 0,
    borderBottomWidth: 3,
    borderLeftWidth: 3,
  },
  cornerBR: {
    position: 'absolute',
    bottom: 0,
    right: 0,
    borderBottomWidth: 3,
    borderRightWidth: 3,
  },
  cameraOverlay: {
    position: 'absolute',
    bottom: 20,
    left: 0,
    right: 0,
    alignItems: 'center',
  },
  shutterButton: {
    width: 68,
    height: 68,
    borderRadius: 34,
    backgroundColor: 'rgba(255, 255, 255, 0.3)',
    justifyContent: 'center',
    alignItems: 'center',
  },
  shutterRing: {
    width: 54,
    height: 54,
    borderRadius: 27,
    backgroundColor: '#2E7D32',
    justifyContent: 'center',
    alignItems: 'center',
  },
  previewContainer: {
    height: 420,
    position: 'relative',
  },
  previewImage: {
    flex: 1,
    resizeMode: 'cover',
  },
  previewOverlay: {
    position: 'absolute',
    bottom: 16,
    left: 0,
    right: 0,
    alignItems: 'center',
  },
  rescanButton: {
    flexDirection: 'row',
    alignItems: 'center',
    backgroundColor: 'rgba(0, 0, 0, 0.75)',
    paddingHorizontal: 18,
    paddingVertical: 10,
    borderRadius: 24,
  },
  rescanButtonText: {
    color: '#ffffff',
    fontWeight: '700',
    fontSize: 13,
  },
  loadingBox: {
    paddingVertical: 12,
  },
  detectionSection: {
    gap: 12,
    marginTop: 4,
  },
  scanMoreButton: {
    flexDirection: 'row',
    alignItems: 'center',
    justifyContent: 'center',
    backgroundColor: '#FFFFFF',
    borderWidth: 1.5,
    borderColor: '#2E7D32',
    borderRadius: 14,
    paddingVertical: 13,
    marginTop: 4,
  },
  scanMoreButtonText: {
    color: '#2E7D32',
    fontWeight: '700',
    fontSize: 14,
  },
});

export default CameraScreen;
