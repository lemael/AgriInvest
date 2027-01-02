/** On écrit souvent un numéro avec des espaces, des points ou des tirets. L'API ne les accepte pas. */
export const cleanPhone = (text: string) => text.replace(/[\s.()-]/g, '')
