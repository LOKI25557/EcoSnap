import { RecyclingCenter } from './types';

export class CenterFilter {
  /**
   * Filters centers by a specific accepted material.
   */
  static byMaterial(centers: RecyclingCenter[], material: string): RecyclingCenter[] {
    if (!material) return centers;
    const lowerMaterial = material.toLowerCase().trim();
    const cleanMaterial = lowerMaterial.replace(/[\s_\-]/g, '');

    const aliases: Record<string, string[]> = {
      plastic: ['plastic', 'pet'],
      paper: ['paper', 'cardboard'],
      glass: ['glass', 'bottle'],
      metal: ['metal', 'aluminum', 'tin', 'can'],
      organic: ['organic', 'compost', 'food', 'wood'],
      ewaste: ['ewaste', 'e-waste', 'electronic', 'battery', 'metal'],
    };

    const targetKeywords = aliases[cleanMaterial] || [lowerMaterial];

    return centers.filter(center => 
      center.acceptedMaterials.some(m => {
        const lowerM = m.toLowerCase();
        const cleanM = lowerM.replace(/[\s_\-]/g, '');
        return lowerM.includes(lowerMaterial) ||
               cleanM.includes(cleanMaterial) ||
               targetKeywords.some(kw => lowerM.includes(kw) || cleanM.includes(kw.replace(/[\s_\-]/g, '')));
      })
    );
  }

  /**
   * Filters centers with a rating greater than or equal to the minimum rating.
   */
  static byMinimumRating(centers: RecyclingCenter[], minRating: number): RecyclingCenter[] {
    return centers.filter(center => center.rating >= minRating);
  }
}
