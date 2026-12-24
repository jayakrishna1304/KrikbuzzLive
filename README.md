# Krikbuzz Live web
`npm install && cp .env.example .env && npm run dev` (http://localhost:5173)

On deploy set VITE_API_URL=https://... and VITE_WS_URL=wss://.../ws, then rebuild.

## Backend CORS (Express; CORS is set on the server, not in React)
    const origins = process.env.CORS_ORIGIN.split(','); // http://localhost:5173,https://your-app.vercel.app
    app.use(require('cors')({ origin: origins, allowedHeaders: ['Content-Type', 'Authorization'] }));
    // WebSockets ignore CORS, so check the Origin header:
    new WebSocketServer({ server, path: '/ws', verifyClient: ({ origin }) => origins.includes(origin) });
The project tests may connect without an Origin header: allow that case in verifyClient.

## Message shapes assumed (match your backend)
- ball: {type,seq,innings,over (from 1),ball,runs,extras,extraType,wicket,wicketType,batter,bowler,commentary?}
- commentary: {type,seq,text}
- chat: {type,id,name,text}
- leaderboard: [{name,points}]; user: {id,name,email,role}

## More assumed shapes
- match: {id,teamA,teamB,status:'live'|'upcoming',startTime?}
- summary (WebSocket, at innings end): {type:'summary',innings,text,highlights:[]}
