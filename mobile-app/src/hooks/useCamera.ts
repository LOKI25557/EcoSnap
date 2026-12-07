import { useState, useRef } from 'react';
import { CameraView, CameraCapturedPicture, useCameraPermissions } from 'expo-camera';

export const useCamera = () => {
  const [permission, requestPermission] = useCameraPermissions();
  const cameraRef = useRef<CameraView>(null);
  const [capturedImage, setCapturedImage] = useState<CameraCapturedPicture | null>(null);
  const [isCameraReady, setIsCameraReady] = useState(false);

  const takePicture = async (): Promise<CameraCapturedPicture | null> => {
    if (cameraRef.current) {
      try {
        const photo = await cameraRef.current.takePictureAsync({
          quality: 0.8,
          base64: false,
        });
        if (photo) {
          setCapturedImage(photo);
          return photo;
        }
      } catch (error) {
        console.error('Failed to take picture:', error);
      }
    } else {
      console.warn('takePicture called but cameraRef.current is null');
    }
    return null;
  };

  const retakePicture = () => {
    setCapturedImage(null);
  };

  const onCameraReady = () => {
    setIsCameraReady(true);
  };

  return {
    permission,
    requestPermission,
    cameraRef,
    capturedImage,
    takePicture,
    retakePicture,
    onCameraReady,
    isCameraReady,
  };
};
