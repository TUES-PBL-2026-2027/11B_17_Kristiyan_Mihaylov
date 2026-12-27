import { File } from 'expo-file-system';

export const readPhoto = async (uri: string): Promise<Blob> => new File(uri);
