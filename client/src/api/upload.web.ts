export const readPhoto = async (uri: string): Promise<Blob> => (await fetch(uri)).blob();
