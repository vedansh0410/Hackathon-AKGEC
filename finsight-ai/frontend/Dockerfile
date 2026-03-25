# ── Build stage ───────────────────────────────────────────────────────────────
FROM node:20-alpine AS builder
WORKDIR /app

# Accept backend API URL as build argument
ARG REACT_APP_API_URL=""
ENV REACT_APP_API_URL=$REACT_APP_API_URL

# Set production environment for smaller build
ENV NODE_ENV=production
ENV GENERATE_SOURCEMAP=false
ENV INLINE_RUNTIME_CHUNK=false

# Copy package files and install
COPY package.json ./
RUN npm install --legacy-peer-deps && \
    npm install ajv@^8.17.1 ajv-keywords@^5.1.0 --legacy-peer-deps

# Copy source and build
COPY . .
RUN npm run build

# ── Runtime stage (nginx) ──────────────────────────────────────────────────────
FROM nginx:alpine
COPY --from=builder /app/build /usr/share/nginx/html
COPY nginx.conf /etc/nginx/conf.d/default.conf
EXPOSE 80
CMD ["nginx", "-g", "daemon off;"]