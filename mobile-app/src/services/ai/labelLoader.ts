import { Asset } from 'expo-asset';
import * as FileSystem from 'expo-file-system';

const DEFAULT_LABELS = [
  'Plastic',
  'Paper',
  'Glass',
  'Metal',
  'Cardboard',
  'Organic',
  'Battery',
  'E-waste',
];

class LabelLoader {
  private labels: string[] = [];
  private loadPromise: Promise<void> | null = null;

  resetCache(): void {
    this.labels = [];
    this.loadPromise = null;
  }

  /**
   * Load and parse labels from assets/models/labels.txt
   * Uses caching to only load once.
   */
  async loadLabels(): Promise<void> {
    if (this.labels.length > 0) {
      return;
    }

    if (this.loadPromise) {
      return this.loadPromise;
    }

    this.loadPromise = (async () => {
      try {
        const asset = Asset.fromModule(require('../../../assets/models/labels.txt'));
        await asset.downloadAsync();
        
        const fileUri = asset.localUri || asset.uri;
        if (!fileUri) {
          throw new Error('Could not resolve labels.txt URI');
        }

        const fileContent = await FileSystem.readAsStringAsync(fileUri);
        
        this.labels = fileContent
          .replace(/^\ufeff/, '')
          .split('\n')
          .map(line => line.trim())
          .filter(line => line.length > 0);
          
      } catch (error) {
        console.warn('Could not load labels.txt, falling back to standard labels:', error);
        this.labels = [...DEFAULT_LABELS];
      }
    })();

    return this.loadPromise;
  }

  /**
   * Get label by its class index
   */
  getLabel(index: number): string {
    const list = this.labels.length > 0 ? this.labels : DEFAULT_LABELS;
    if (index >= 0 && index < list.length) {
      return list[index];
    }
    return 'Unknown';
  }

  /**
   * Get all loaded labels
   */
  getAllLabels(): string[] {
    return this.labels.length > 0 ? [...this.labels] : [...DEFAULT_LABELS];
  }
}

export const labelLoader = new LabelLoader();
