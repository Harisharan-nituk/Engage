(function (global) {
  function Engage(options) {
    this.baseUrl = (options && options.baseUrl) || 'http://localhost:8080'
    this.apiKey = options && options.apiKey
  }

  Engage.prototype.request = function (method, path, body) {
    return fetch(this.baseUrl + path, {
      method: method,
      headers: {
        'Content-Type': 'application/json',
        'X-Api-Key': this.apiKey || ''
      },
      body: body ? JSON.stringify(body) : undefined
    }).then(function (response) {
      return response.json().then(function (payload) {
        if (!response.ok) {
          throw new Error(payload && payload.message ? payload.message : 'Request failed')
        }
        return payload
      })
    })
  }

  Engage.prototype.identify = function (customer) {
    return this.request('POST', '/api/v1/sdk/identify', customer)
  }

  Engage.prototype.track = function (event) {
    return this.request('POST', '/api/v1/sdk/events', event)
  }

  Engage.prototype.registerPush = function (customerId, pushToken, platform) {
    return this.request('PUT', '/api/v1/sdk/push', { customerId: customerId, pushToken: pushToken, platform: platform })
  }

  Engage.prototype.saveDevices = function (customerId, devices) {
    return this.request('PUT', '/api/v1/sdk/customers/' + encodeURIComponent(customerId) + '/devices', devices)
  }

  Engage.prototype.inbox = function (customerId) {
    return this.request('GET', '/api/v1/sdk/inbox?customerId=' + encodeURIComponent(customerId))
  }

  Engage.prototype.cards = function (customerId) {
    return this.request('GET', '/api/v1/sdk/cards?customerId=' + encodeURIComponent(customerId))
  }

  Engage.prototype.onsite = function (customerId) {
    return this.request('GET', '/api/v1/sdk/onsite?customerId=' + encodeURIComponent(customerId))
  }

  Engage.prototype.personalization = function (customerId, page) {
    var query = '/api/v1/sdk/personalization?customerId=' + encodeURIComponent(customerId)
    if (page) query += '&page=' + encodeURIComponent(page)
    return this.request('GET', query)
  }

  global.Engage = Engage
})(window)
