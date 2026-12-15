# Build: docker build -t chessena-socket server/socket
FROM node:20-alpine
WORKDIR /app
COPY package.json package-lock.json ./
RUN npm ci --omit=dev
COPY server.js ChessEngine.js ./
# Cấu hình qua biến môi trường: JWT_SECRET, INTERNAL_API_KEY, BACKEND_URL, PORT
EXPOSE 3001
CMD ["node", "server.js"]
