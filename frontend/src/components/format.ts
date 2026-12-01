const dateTime = new Intl.DateTimeFormat('pt-BR', { dateStyle: 'short', timeStyle: 'short' });
const money = new Intl.NumberFormat('pt-BR', { style: 'currency', currency: 'BRL' });

export const formatDateTime = (value: string) => dateTime.format(new Date(value));
export const formatMoney = (value: number) => money.format(value);

/** "2027-01-01T10:00:00" → "2027-01-01T10:00", formato do input datetime-local. */
export const toInputDateTime = (value: string) => value.slice(0, 16);
