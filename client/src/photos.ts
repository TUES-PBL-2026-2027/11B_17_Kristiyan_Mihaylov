import { ImageManipulator, SaveFormat } from 'expo-image-manipulator';
import { launchImageLibraryAsync } from 'expo-image-picker';

export const MAX_PHOTOS = 5;
const MAX_SIDE = 1600;

async function shrink({ uri, width, height }: { uri: string; width: number; height: number }): Promise<string> {
  const image = ImageManipulator.manipulate(uri);
  if (Math.max(width, height) > MAX_SIDE) {
    image.resize(width > height ? { width: MAX_SIDE } : { height: MAX_SIDE });
  }
  const rendered = await image.renderAsync();
  return (await rendered.saveAsync({ format: SaveFormat.JPEG, compress: 0.75 })).uri;
}

export async function pickPhotos(limit: number): Promise<string[]> {
  const result = await launchImageLibraryAsync({
    mediaTypes: ['images'],
    allowsMultipleSelection: true,
    selectionLimit: limit,
  });
  return Promise.all((result.assets ?? []).slice(0, limit).map(shrink));
}
