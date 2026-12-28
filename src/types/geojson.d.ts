declare namespace GeoJSON {
  type Position = number[];

  interface Point {
    type: 'Point';
    coordinates: Position;
  }

  interface LineString {
    type: 'LineString';
    coordinates: Position[];
  }

  interface Polygon {
    type: 'Polygon';
    coordinates: Position[][];
  }

  interface MultiPolygon {
    type: 'MultiPolygon';
    coordinates: Position[][][];
  }

  type Geometry = Point | LineString | Polygon | MultiPolygon;

  interface Feature<G extends Geometry = Geometry, P = Record<string, unknown>> {
    type: 'Feature';
    geometry: G;
    properties: P;
    id?: string | number;
  }

  interface FeatureCollection<G extends Geometry = Geometry, P = Record<string, unknown>> {
    type: 'FeatureCollection';
    features: Array<Feature<G, P>>;
  }
}
