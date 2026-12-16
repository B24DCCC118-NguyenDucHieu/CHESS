# Build: docker build -t chessena-socket server/socket
# Node 22 LTS (Node 20 đã hết hạn hỗ trợ từ 04/2026)
FROM node:22-alpine
WORKDIR /app
COPY package.json package-lock.json ./
RUN npm ci --omit=dev
COPY server.js ChessEngine.js ./
# Cấu hình qua biến môi trường: JWT_SECRET, INTERNAL_API_KEY, BACKEND_URL, PORT
EXPOSE 3001
CMD ["node", "server.js"]
