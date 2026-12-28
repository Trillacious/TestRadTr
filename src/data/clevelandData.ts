export interface ClevelandPublicPlace {
  id: string;
  name: string;
  category: string;
  address: string;
  latitude: number;
  longitude: number;
  keywords: string[];
}

export const BRADLEY_CENTER = {
  latitude: 35.1606,
  longitude: -84.875,
  zoom: 13,
};

export const BRADLEY_VIEWBOX = '-85.08,35.34,-84.62,34.98';

export const CLEVELAND_SAFETY_MESSAGES: string[] = [
  'Eyes up on Paul Huff Parkway — watch your turn signals and your neighbors.',
  'Lock your doors tonight; even friendly raccoons check handles in Cleveland.',
  'Slow down in school zones — coffee gets cold, tickets get expensive.',
  'Check on your neighbors during storms and keep flashlights handy.',
  'Hands on the wheel, phone on the dash — Cleveland streets thank you.',
  'See a hazard or outage? Pin it on the Trill Safe Hood map in seconds.',
  'Use crosswalks on Ocoee Street — reflective gear beats surprise braking.',
  'Good neighbors wave; Trill neighbors wave and share road alerts.',
];

export const CLEVELAND_PUBLIC_PLACES: ClevelandPublicPlace[] = [
  {
    id: 'place_city_hall',
    name: 'Cleveland City Hall',
    category: 'Civic',
    address: '190 Church St NE, Cleveland, TN 37311',
    latitude: 35.1608,
    longitude: -84.8746,
    keywords: ['cleveland city hall', 'city hall', '190 church'],
  },
  {
    id: 'place_courthouse',
    name: 'Bradley County Courthouse',
    category: 'Civic',
    address: '155 N Ocoee St, Cleveland, TN 37311',
    latitude: 35.1606,
    longitude: -84.8765,
    keywords: ['bradley county courthouse', 'cleveland courthouse', 'courthouse', '155 n ocoee', '155 broad'],
  },
  {
    id: 'place_cpd',
    name: 'Cleveland City Police Department',
    category: 'Safety',
    address: '100 Church St NE, Cleveland, TN 37311',
    latitude: 35.15949,
    longitude: -84.87428,
    keywords: ['cleveland city police', 'cleveland police', 'cleveland pd', 'police department', '100 church'],
  },
  {
    id: 'place_sheriff',
    name: "Bradley County Sheriff's Office",
    category: 'Safety',
    address: '2290 Blythe Ave SE, Cleveland, TN 37311',
    latitude: 35.13334,
    longitude: -84.88323,
    keywords: ['bradley county sheriff', 'bradley sheriff', "sheriff's office", 'sheriffs office', '2290 blythe'],
  },
  {
    id: 'place_cscc',
    name: 'Cleveland State Community College',
    category: 'School',
    address: '3535 Adkisson Dr NW, Cleveland, TN 37312',
    latitude: 35.1972,
    longitude: -84.8926,
    keywords: ['cleveland state community college', 'cleveland state', 'cscc', 'adkisson drive', '3535 adkisson'],
  },
  {
    id: 'place_walmart_paul_huff',
    name: 'Walmart Supercenter',
    category: 'Business',
    address: '4495 Keith St NW, Cleveland, TN 37312',
    latitude: 35.2055,
    longitude: -84.8866,
    keywords: ['walmart supercenter', 'walmart', 'wal-mart', '4495 keith'],
  },
  {
    id: 'place_home_depot',
    name: 'The Home Depot',
    category: 'Business',
    address: '4335 Keith St NW, Cleveland, TN 37312',
    latitude: 35.2028,
    longitude: -84.8842,
    keywords: ['the home depot', 'home depot', '4335 keith'],
  },
  {
    id: 'place_lowes',
    name: "Lowe's",
    category: 'Business',
    address: '4250 Keith St NW, Cleveland, TN 37312',
    latitude: 35.2016,
    longitude: -84.8884,
    keywords: ["lowe's", 'lowes', '4250 keith'],
  },
  {
    id: 'place_tennova',
    name: 'Tennova Healthcare Cleveland',
    category: 'Medical',
    address: '2305 Chambliss Ave NW, Cleveland, TN 37311',
    latitude: 35.1795,
    longitude: -84.878,
    keywords: ['tennova healthcare', 'tennova', 'bradley medical', 'chambliss ave', 'westside dr'],
  },
  {
    id: 'place_lee_u',
    name: 'Lee University',
    category: 'School',
    address: '1120 N Ocoee St, Cleveland, TN 37311',
    latitude: 35.1645,
    longitude: -84.8712,
    keywords: ['lee university', 'lee u', '1120 n ocoee'],
  },
  {
    id: 'place_target',
    name: 'Target Cleveland',
    category: 'Business',
    address: '4570 Frontage Rd NW, Cleveland, TN 37312',
    latitude: 35.2068,
    longitude: -84.892,
    keywords: ['target', 'frontage rd', 'frontage road'],
  },
];

export const CLEVELAND_PUBLIC_PLACES_GEOJSON = {
  type: 'FeatureCollection' as const,
  features: CLEVELAND_PUBLIC_PLACES.map((p) => ({
    type: 'Feature' as const,
    properties: {
      id: p.id,
      name: p.name,
      address: p.address,
      category: p.category,
    },
    geometry: {
      type: 'Point' as const,
      coordinates: [p.longitude, p.latitude],
    },
  })),
};

export const CLEVELAND_BOUNDARY_GEOJSON = {
  type: 'FeatureCollection' as const,
  features: [
    {
      type: 'Feature' as const,
      properties: { name: 'Cleveland, Tennessee', source: 'Tennessee ArcGIS City Boundaries' },
      geometry: {
        type: 'Polygon' as const,
        coordinates: [
          [
            [-84.9179, 35.198], [-84.8954, 35.1897], [-84.91, 35.1812], [-84.8919, 35.1733],
            [-84.8966, 35.1537], [-84.9477, 35.1615], [-84.9715, 35.1361], [-84.9512, 35.1468],
            [-84.9392, 35.1322], [-84.8995, 35.1515], [-84.9178, 35.1283], [-84.9091, 35.1195],
            [-84.8902, 35.1325], [-84.8864, 35.1187], [-84.8615, 35.1267], [-84.8563, 35.1504],
            [-84.8248, 35.1482], [-84.7887, 35.2218], [-84.817, 35.1891], [-84.8377, 35.194],
            [-84.8175, 35.2293], [-84.8446, 35.2424], [-84.8128, 35.2881], [-84.8619, 35.2208],
            [-84.8933, 35.2254], [-84.911, 35.2044], [-84.9225, 35.2158], [-84.9309, 35.2029],
            [-84.9179, 35.198],
          ],
        ],
      },
    },
    {
      type: 'Feature' as const,
      properties: { name: 'Bradley County, Tennessee', source: 'Tennessee ArcGIS County Boundaries' },
      geometry: {
        type: 'Polygon' as const,
        coordinates: [
          [
            [-85.0085, 35.0927], [-84.9952, 35.0752], [-85.0015, 35.0457], [-84.9612, 35.0152],
            [-84.977, 34.9877], [-84.7759, 34.9877], [-84.7353, 35.0814], [-84.7474, 35.086],
            [-84.6999, 35.171], [-84.697, 35.2284], [-84.716, 35.2329], [-84.6975, 35.2527],
            [-84.7404, 35.2565], [-84.7526, 35.274], [-84.7265, 35.2763], [-84.7267, 35.2907],
            [-84.7516, 35.2881], [-84.8776, 35.3579], [-84.8841, 35.3292], [-84.9275, 35.2889],
            [-84.9402, 35.2977], [-85.0032, 35.1961], [-85.0266, 35.1362], [-85.0085, 35.0927],
          ],
        ],
      },
    },
  ],
};
