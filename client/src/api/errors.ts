export class ApiError extends Error {
  constructor(
    readonly status: number,
    readonly detail: string,
    readonly fields: Record<string, string> = {},
  ) {
    super(detail);
  }
}

const translations: [RegExp, string][] = [
  [/Invalid email or password/, 'Грешен имейл или парола.'],
  [/Email is not verified/, 'Имейлът още не е потвърден. Отвори линка, който ти изпратихме.'],
  [/Account is disabled/, 'Профилът е спрян.'],
  [/Email .* already registered/, 'Вече има профил с този имейл.'],
  [/Phone number .* already registered/, 'Вече има профил с този телефон.'],
  [/token is invalid or has expired/, 'Линкът е невалиден или е изтекъл. Поискай нов.'],
  [
    /No verified user with email|User not found/,
    'Няма потвърден профил с този имейл. Човекът първо трябва да се регистрира.',
  ],
  [/at your own company/, 'Не можеш да запазиш оглед при фирма, в която работиш.'],
  [/already invited/, 'Този човек вече има покана, която чака отговор.'],
  [/Invitation .* was not found/, 'Поканата вече не е активна.'],
  [/is already an admin/, 'Този човек вече е администратор.'],
  [/Only the system admin/, 'Само системният администратор може да управлява администраторите.'],
  [/already a member/, 'Този човек вече е в екипа.'],
  [/Company with EIK .* already exists/, 'Вече има фирма с този ЕИК.'],
  [/already been reviewed/, 'Фирмата вече е прегледана.'],
  [/is not approved/, 'Фирмата още не е одобрена.'],
  [/not available at this time/, 'Майсторът вече е зает в този час. Избери друг час или майстор.'],
  [/has not taken place yet/, 'Цена се въвежда след часа на огледа.'],
  [/already has an offer/, 'За тази заявка вече има цена.'],
  [/is not open/, 'Заявката вече е приключена.'],
  [/is not pending/, 'По тази цена вече има решение.'],
  [/already assigned/, 'Майсторът вече е в екипа за този обект.'],
  [/is already reviewed/, 'Вече си оценил този ремонт.'],
  [/is not completed yet/, 'Можеш да оцениш, след като ремонтът завърши.'],
  [/status cannot change/, 'Статусът вече е сменен. Опресни екрана.'],
  [/already completed or cancelled/, 'Обектът вече е приключен.'],
  [/Only JPEG and PNG/, 'Снимките трябва да са JPEG или PNG.'],
  [/can have up to/, 'Можеш да добавиш най-много 5 снимки.'],
  [/was not found/, 'Не е намерено или нямаш достъп.'],
];

const byStatus: Record<number, string> = {
  0: 'Няма връзка със сървъра. Провери интернета и опитай пак.',
  400: 'Провери попълнените полета.',
  401: 'Влез отново, за да продължиш.',
  403: 'Нямаш право на това действие.',
  404: 'Не е намерено или нямаш достъп.',
  409: 'Данните вече са променени. Опресни и опитай пак.',
  413: 'Снимките са твърде големи. Една снимка може да е до 5 MB.',
  503: 'Услугата временно не работи. Опитай след малко.',
};

const fieldMessages: Record<string, string> = {
  firstName: 'Въведи име.',
  lastName: 'Въведи фамилия.',
  phoneNumber: 'Въведи телефон като 0888123456.',
  email: 'Въведи валиден имейл.',
  password: 'Поне 8 знака, на латиница.',
  newPassword: 'Поне 8 знака, на латиница.',
  companyName: 'Въведи име на фирмата.',
  EIK: 'ЕИК е 9 или 13 цифри.',
  city: 'Въведи град.',
  address: 'Въведи адрес.',
  title: 'Въведи кратко заглавие, до 150 знака.',
  description: 'Въведи описание.',
  desiredDeadline: 'Избери днешна или бъдеща дата.',
  deadline: 'Избери днешна или бъдеща дата.',
  inspectionAt: 'Избери бъдещ час.',
  price: 'Въведи цена над 0, с до 2 знака след запетаята.',
  reason: 'Напиши причина.',
  rating: 'Избери от 1 до 5 звезди.',
  comment: 'Напиши до 1000 знака.',
  updateIntervalDays: 'Избери колко често ще има ъпдейт.',
};

export function errorMessage(error: unknown): string {
  if (!(error instanceof ApiError)) {
    return 'Нещо се обърка. Опитай пак.';
  }
  const match = translations.find(([pattern]) => pattern.test(error.detail));
  return match?.[1] ?? byStatus[error.status] ?? 'Нещо се обърка. Опитай пак.';
}

export function fieldError(error: unknown, field: string): string | undefined {
  if (!(error instanceof ApiError) || !error.fields[field]) {
    return undefined;
  }
  return fieldMessages[field] ?? 'Провери това поле.';
}
