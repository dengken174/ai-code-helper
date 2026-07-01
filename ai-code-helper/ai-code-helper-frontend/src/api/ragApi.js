// src/api/ragApi.js
import request from './chatApi' // 你项目里 axios 实例就在 chatApi 里

export function getRagPage(params) {
    return request.get('/api/admin/rag/page', { params })
}

export function addRagDocument(data) {
    return request.post('/api/admin/rag/add', data)
}

export function deleteRagDocument(id) {
    return request.delete('/api/admin/rag/delete', {
        params: { id }
    })
}

export function enableRagDocument(id, enable) {
    return request.post('/api/admin/rag/enable', null, {
        params: { id, enable }
    })
}

export function embeddingRagDocument(id) {
    return request.post('/api/admin/rag/embedding', null, {
        params: { id }
    })
}
