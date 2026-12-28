import Svg, { Circle, Ellipse, G, Line, Path, Rect } from 'react-native-svg';

export function LogoMark({ size = 34, inverted = false }: { size?: number; inverted?: boolean }) {
  return (
    <Svg width={size} height={size} viewBox="0 0 48 48">
      <Rect width="48" height="48" rx="13" fill={inverted ? '#FFFFFF' : '#1356E0'} />
      <Path
        d="M10 23.5 24 12l14 11.5"
        fill="none"
        stroke={inverted ? '#0A2C74' : '#FFFFFF'}
        strokeWidth="5"
        strokeLinecap="round"
        strokeLinejoin="round"
      />
      <Path
        d="m17.5 31 5.2 5 9.3-9.5"
        fill="none"
        stroke={inverted ? '#2E7BFF' : '#9CC4FF'}
        strokeWidth="5"
        strokeLinecap="round"
        strokeLinejoin="round"
      />
    </Svg>
  );
}

export function RepairScene({ width }: { width: number }) {
  return (
    <Svg width={width} height={(width * 230) / 400} viewBox="0 0 400 230">
      <Circle cx="232" cy="112" r="104" fill="#FFFFFF" opacity="0.08" />
      <Circle cx="232" cy="112" r="76" fill="#FFFFFF" opacity="0.08" />
      <G fill="#FFFFFF" opacity="0.3">
        <Path d="M46 62a13 13 0 0 1 24-7 11 11 0 0 1 18 7 9 9 0 0 1-1 18H48a9 9 0 0 1-2-18Z" />
        <Path d="M336 38a10 10 0 0 1 18-5 9 9 0 0 1 14 5 7 7 0 0 1-1 14h-30a7 7 0 0 1-1-14Z" />
      </G>
      <Ellipse cx="200" cy="209" rx="188" ry="13" fill="#071C4D" opacity="0.28" />

      <Rect x="345" y="158" width="7" height="48" rx="3" fill="#0A2C74" />
      <Circle cx="348" cy="138" r="27" fill="#6FA8FF" />
      <Circle cx="362" cy="152" r="17" fill="#8DB9FF" />
      <Circle cx="336" cy="153" r="15" fill="#A9CBFF" />

      <Rect x="262" y="44" width="17" height="42" rx="2" fill="#C9DDFF" />
      <Rect x="259" y="40" width="23" height="8" rx="2" fill="#FFFFFF" />
      <Path d="M166 104h132v102H166z" fill="#FFFFFF" />
      <Path d="M166 104h132v13H166z" fill="#D5E4FF" />
      <Path d="M150 105 232 38l82 67-9 9-73-59-73 59z" fill="#071C4D" />
      <Path d="M232 38 314 105l-9 9-73-59z" fill="#123C93" />
      <Circle cx="232" cy="84" r="11" fill="#8DB9FF" stroke="#0A2C74" strokeWidth="4" />
      <Rect x="191" y="130" width="34" height="34" rx="3" fill="#8DB9FF" stroke="#0A2C74" strokeWidth="4" />
      <Path d="M208 130v34M191 147h34" stroke="#0A2C74" strokeWidth="3" />
      <Path d="m195 142 7-7" stroke="#FFFFFF" strokeWidth="3" strokeLinecap="round" />
      <Rect x="188" y="167" width="40" height="6" rx="2" fill="#C9DDFF" />
      <Path d="M240 206v-66a5 5 0 0 1 5-5h32a5 5 0 0 1 5 5v66z" fill="#1356E0" stroke="#0A2C74" strokeWidth="4" />
      <Rect x="249" y="144" width="24" height="20" rx="2" fill="#8DB9FF" />
      <Circle cx="274" cy="176" r="3" fill="#FFFFFF" />
      <Rect x="233" y="203" width="56" height="6" rx="2" fill="#C9DDFF" />

      <G stroke="#D3E3FF" strokeWidth="5" strokeLinecap="round">
        <Line x1="292" y1="207" x2="307" y2="92" />
        <Line x1="313" y1="207" x2="326" y2="94" />
        <Path d="M295 187h20M298 168h20M300 149h20M303 130h20M305 111h20" strokeWidth="4" />
      </G>

      <Path d="M28 142a8 8 0 0 1 8-8h66v66H28z" fill="#FFFFFF" />
      <Path d="M102 150h22a8 8 0 0 1 7 4l13 22a8 8 0 0 1 1 4v20h-43z" fill="#2E7BFF" />
      <Path d="M109 157h14l12 20h-26z" fill="#D3E3FF" />
      <Rect x="28" y="184" width="117" height="16" fill="#0A2C74" />
      <Rect x="137" y="181" width="9" height="8" rx="3" fill="#FFFFFF" />
      <Path
        d="m49 160 16-13 16 13"
        stroke="#0A2C74"
        strokeWidth="5"
        fill="none"
        strokeLinecap="round"
        strokeLinejoin="round"
      />
      <Path
        d="m57 168 6 6 11-11"
        stroke="#2E7BFF"
        strokeWidth="5"
        fill="none"
        strokeLinecap="round"
        strokeLinejoin="round"
      />
      <Rect x="34" y="125" width="62" height="5" rx="2" fill="#D3E3FF" />
      <Path d="M44 130v5M86 130v5" stroke="#D3E3FF" strokeWidth="4" />
      <G>
        <Circle cx="54" cy="200" r="12" fill="#071C4D" />
        <Circle cx="54" cy="200" r="5" fill="#C9DDFF" />
        <Circle cx="121" cy="200" r="12" fill="#071C4D" />
        <Circle cx="121" cy="200" r="5" fill="#C9DDFF" />
      </G>

      <G transform="translate(151 122)">
        <Path d="M4 52h9v32H3zM17 52h9l1 32h-9z" fill="#0A2C74" />
        <Path d="M1 81h13v6H-1zM16 81h13l2 6H16z" fill="#071C4D" />
        <Path d="M2 29a8 8 0 0 1 8-8h11a8 8 0 0 1 8 8v28H2z" fill="#8DB9FF" />
        <Path d="M8 21h4v16h7V21h4v36H8z" fill="#1356E0" />
        <Path
          d="M4 27-8 38l-1-12"
          stroke="#8DB9FF"
          strokeWidth="7"
          fill="none"
          strokeLinecap="round"
          strokeLinejoin="round"
        />
        <Path d="M-9 26v-17" stroke="#FFFFFF" strokeWidth="4" strokeLinecap="round" />
        <Path d="M-15 8a6 6 0 0 1 3-7v5h6V1a6 6 0 0 1-3 12 6 6 0 0 1-6-5Z" fill="#FFFFFF" />
        <Path
          d="m27 28 5 13-3 11"
          stroke="#8DB9FF"
          strokeWidth="7"
          fill="none"
          strokeLinecap="round"
          strokeLinejoin="round"
        />
        <Circle cx="15.500" cy="11" r="9" fill="#F0C6A4" />
        <Path d="M5 9a10.500 10.500 0 0 1 21 0z" fill="#FFFFFF" />
        <Path d="M3 9h26" stroke="#D3E3FF" strokeWidth="3.500" strokeLinecap="round" />
      </G>
    </Svg>
  );
}

export function EmptyScene() {
  return (
    <Svg width={150} height={104} viewBox="0 0 150 104">
      <Ellipse cx="75" cy="95" rx="62" ry="7" fill="#D5E4FF" />
      <Path d="M52 42v-9a9 9 0 0 1 9-9h28a9 9 0 0 1 9 9v9" stroke="#0A2C74" strokeWidth="6" fill="none" />
      <Rect x="24" y="42" width="102" height="50" rx="9" fill="#1356E0" />
      <Path d="M24 51a9 9 0 0 1 9-9h84a9 9 0 0 1 9 9v12H24z" fill="#2E7BFF" />
      <Rect x="65" y="55" width="20" height="16" rx="4" fill="#FFFFFF" />
      <Path
        d="m70 63 4 4 7-7"
        stroke="#1356E0"
        strokeWidth="3"
        fill="none"
        strokeLinecap="round"
        strokeLinejoin="round"
      />
      <Path d="M112 34V13M106 13h12" stroke="#8DB9FF" strokeWidth="6" strokeLinecap="round" />
      <Path d="m35 35 2-22M31 12l12 2" stroke="#8DB9FF" strokeWidth="6" strokeLinecap="round" />
      <Circle cx="15" cy="30" r="4" fill="#C9DDFF" />
      <Circle cx="138" cy="24" r="5" fill="#C9DDFF" />
    </Svg>
  );
}

export function MailScene({ width, verified = false }: { width: number; verified?: boolean }) {
  return (
    <Svg width={width} height={(width * 230) / 400} viewBox="0 0 400 230">
      <Circle cx="200" cy="112" r="108" fill="#FFFFFF" opacity="0.08" />
      <Circle cx="200" cy="112" r="80" fill="#FFFFFF" opacity="0.08" />
      <G fill="#FFFFFF" opacity="0.3">
        <Path d="M40 74a13 13 0 0 1 24-7 11 11 0 0 1 18 7 9 9 0 0 1-1 18H42a9 9 0 0 1-2-18Z" />
        <Path d="M326 46a10 10 0 0 1 18-5 9 9 0 0 1 14 5 7 7 0 0 1-1 14h-30a7 7 0 0 1-1-14Z" />
      </G>
      <Ellipse cx="200" cy="210" rx="170" ry="12" fill="#071C4D" opacity="0.28" />

      <Rect x="50" y="172" width="54" height="36" fill="#D5E4FF" />
      <Path d="m42 175 35-29 35 29-6 6-29-24-29 24z" fill="#071C4D" />
      <Path d="M70 208v-19a3 3 0 0 1 3-3h9a3 3 0 0 1 3 3v19z" fill="#1356E0" />

      <Rect x="329" y="170" width="6" height="38" rx="3" fill="#0A2C74" />
      <Circle cx="332" cy="153" r="23" fill="#6FA8FF" />
      <Circle cx="344" cy="165" r="14" fill="#8DB9FF" />
      <Circle cx="321" cy="166" r="13" fill="#A9CBFF" />

      <Path d="M122 116 194 60a10 10 0 0 1 12 0l72 56v80a12 12 0 0 1-12 12H134a12 12 0 0 1-12-12z" fill="#0A2C74" />
      <Path d="M144 30a8 8 0 0 1 8-8h96a8 8 0 0 1 8 8v142H144z" fill="#FFFFFF" />
      <Path
        d="m173 69 27-22 27 22"
        stroke="#0A2C74"
        strokeWidth="9"
        fill="none"
        strokeLinecap="round"
        strokeLinejoin="round"
      />
      <Path
        d="m187 83 10 10 18-19"
        stroke="#2E7BFF"
        strokeWidth="9"
        fill="none"
        strokeLinecap="round"
        strokeLinejoin="round"
      />
      <Rect x="168" y="112" width="64" height="7" rx="3.500" fill="#C9DDFF" />
      <Rect x="178" y="126" width="44" height="7" rx="3.500" fill="#D5E4FF" />
      <Path d="M122 118v78a12 12 0 0 0 4 9l66-45z" fill="#8DB9FF" />
      <Path d="M278 118v78a12 12 0 0 1-4 9l-66-45z" fill="#6FA8FF" />
      <Path d="m126 205 66-48a14 14 0 0 1 16 0l66 48a12 12 0 0 1-8 3H134a12 12 0 0 1-8-3z" fill="#D3E3FF" />

      {verified ? (
        <G>
          <Circle cx="258" cy="40" r="25" fill="#FFFFFF" />
          <Circle cx="258" cy="40" r="20" fill="#2E7BFF" />
          <Path
            d="m249 41 6 6 12-13"
            stroke="#FFFFFF"
            strokeWidth="5"
            fill="none"
            strokeLinecap="round"
            strokeLinejoin="round"
          />
        </G>
      ) : null}
    </Svg>
  );
}
