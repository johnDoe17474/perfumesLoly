import { colorDeFamilia, separarValores } from './familias';

describe('colorDeFamilia', () => {
  it('reconoce la familia por la palabra con la que empieza', () => {
    expect(colorDeFamilia('Amaderada aromática')).toEqual(colorDeFamilia('amaderada'));
  });

  it('ignora acentos y mayúsculas', () => {
    expect(colorDeFamilia('CÍTRICA')).toEqual(colorDeFamilia('citrica'));
  });

  it('usa un color neutro si la familia no tiene color o no viene', () => {
    expect(colorDeFamilia('Acuática')).toEqual(colorDeFamilia(undefined));
  });
});

describe('separarValores', () => {
  it('separa por comas, limpia espacios y pone mayúscula inicial', () => {
    expect(separarValores('Oficina, noche ,')).toEqual(['Oficina', 'Noche']);
  });

  it('devuelve una lista vacía si no hay texto', () => {
    expect(separarValores(undefined)).toEqual([]);
  });
});
